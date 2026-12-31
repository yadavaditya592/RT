package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AppDatabase
import com.example.data.ChallanRepository
import com.example.data.CompanyEntity
import com.example.data.ExtractedChallanResult
import com.example.data.InwardChallanEntity
import com.example.data.OutwardDispatchEntity
import com.example.data.OutwardLineDraft
import com.example.data.OutwardLineItemEntity
import com.example.data.PlaceholderAiRepository
import com.example.util.DateUtils
import com.example.util.PhotoStorageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    INWARD("Inward"),
    OUTWARD("Outward"),
    HISTORY("Company History"),
    SETTINGS("Settings")
}

data class InwardChallanUi(
    val entity: InwardChallanEntity,
    val dispatchedQty: Int,
    val availableQty: Int
)

data class OutwardDispatchUi(
    val entity: OutwardDispatchEntity,
    val lineItems: List<OutwardLineItemEntity>,
    val totalQty: Int
)

data class CompanyLedgerUi(
    val company: CompanyEntity,
    val totalInward: Int,
    val totalOutward: Int,
    val balance: Int,
    val inwardCount: Int,
    val dispatchCount: Int
) {
    val progress: Float
        get() = if (totalInward <= 0) 0f else (totalOutward.toFloat() / totalInward.toFloat()).coerceIn(0f, 1f)
}

data class ItemLookupSummary(
    val query: String,
    val matchingBatches: List<InwardChallanUi>,
    val totalInward: Int,
    val totalOutward: Int,
    val totalBalance: Int,
    val companiesInvolved: List<String>
)

data class InwardFormDraft(
    val selectedCompanyId: Long? = null,
    val challanNo: String = "",
    val dateFormatted: String = DateUtils.todayFormatted(),
    val partNoAndDesc: String = "",
    val quantityText: String = "",
    val remarks: String = "",
    val attachedPhotoPath: String? = null,
    val isAiExtracted: Boolean = false
)

data class MainUiState(
    val isLoading: Boolean = true,
    val companies: List<CompanyEntity> = emptyList(),
    val inwards: List<InwardChallanUi> = emptyList(),
    val outwards: List<OutwardDispatchUi> = emptyList(),
    val companyLedgers: List<CompanyLedgerUi> = emptyList(),
    val totalInwardQty: Int = 0,
    val totalOutwardQty: Int = 0,
    val pendingBalance: Int = 0,
    val totalInwardCount: Int = 0,
    val totalDispatchCount: Int = 0,
    val autoUploadOnSelect: Boolean = true,
    val isExtractingPhoto: Boolean = false,
    val lastAiNotice: String? = null,
    val isLiveAiEnabled: Boolean = false,
    val snackbarMessage: String? = null,
    val errorMessage: String? = null,
    val inwardDraft: InwardFormDraft = InwardFormDraft()
) {
    fun nextDispatchNo(companyId: Long?): Int {
        if (companyId == null) return 1
        val maxExisting = outwards
            .filter { it.entity.companyId == companyId }
            .maxOfOrNull { it.entity.dispatchNumber } ?: 0
        return maxExisting + 1
    }

    fun lookupItem(rawQuery: String): ItemLookupSummary? {
        val q = rawQuery.trim()
        if (q.isEmpty()) return null
        val lower = q.lowercase()
        val matches = inwards.filter {
            it.entity.partNoAndDesc.lowercase().contains(lower) ||
                it.entity.challanNo.lowercase().contains(lower) ||
                it.entity.companyName.lowercase().contains(lower)
        }
        return ItemLookupSummary(
            query = q,
            matchingBatches = matches,
            totalInward = matches.sumOf { it.entity.quantity },
            totalOutward = matches.sumOf { it.dispatchedQty },
            totalBalance = matches.sumOf { it.availableQty },
            companiesInvolved = matches.map { it.entity.companyName }.distinct()
        )
    }
}

private data class LocalTransientState(
    val autoUploadOnSelect: Boolean = true,
    val isExtractingPhoto: Boolean = false,
    val lastAiNotice: String? = null,
    val snackbarMessage: String? = null,
    val errorMessage: String? = null,
    val inwardDraft: InwardFormDraft = InwardFormDraft()
)

class MainViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ChallanRepository = ChallanRepository(AppDatabase.getInstance(application)),
    private val aiRepository: AiRepository = PlaceholderAiRepository()
) : AndroidViewModel(application) {

    private val transient = MutableStateFlow(LocalTransientState())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeeded()
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.companies,
        repository.inwardChallans,
        repository.outwardDispatches,
        repository.outwardLineItems,
        transient
    ) { companies, inwardEntities, dispatchEntities, lineItems, local ->
        val dispatchedByInward = lineItems.groupBy { it.inwardChallanId }
            .mapValues { (_, list) -> list.sumOf { it.quantityDispatched } }

        val inwardUis = inwardEntities.map { entity ->
            val dispatched = dispatchedByInward[entity.id] ?: 0
            InwardChallanUi(
                entity = entity,
                dispatchedQty = dispatched,
                availableQty = (entity.quantity - dispatched).coerceAtLeast(0)
            )
        }

        val linesByDispatch = lineItems.groupBy { it.dispatchId }
        val outwardUis = dispatchEntities.map { entity ->
            val lines = linesByDispatch[entity.id].orEmpty()
            OutwardDispatchUi(
                entity = entity,
                lineItems = lines,
                totalQty = lines.sumOf { it.quantityDispatched }
            )
        }

        val ledgers = companies.map { company ->
            val compInwards = inwardUis.filter { it.entity.companyId == company.id }
            val compOutwards = outwardUis.filter { it.entity.companyId == company.id }
            val inSum = compInwards.sumOf { it.entity.quantity }
            val outSum = compOutwards.sumOf { it.totalQty }
            CompanyLedgerUi(
                company = company,
                totalInward = inSum,
                totalOutward = outSum,
                balance = (inSum - outSum).coerceAtLeast(0),
                inwardCount = compInwards.size,
                dispatchCount = compOutwards.size
            )
        }

        val totalIn = inwardUis.sumOf { it.entity.quantity }
        val totalOut = outwardUis.sumOf { it.totalQty }

        val defaultCompanyId = local.inwardDraft.selectedCompanyId
            ?.takeIf { id -> companies.any { it.id == id } }
            ?: companies.firstOrNull()?.id

        MainUiState(
            isLoading = false,
            companies = companies,
            inwards = inwardUis,
            outwards = outwardUis,
            companyLedgers = ledgers,
            totalInwardQty = totalIn,
            totalOutwardQty = totalOut,
            pendingBalance = (totalIn - totalOut).coerceAtLeast(0),
            totalInwardCount = inwardUis.size,
            totalDispatchCount = outwardUis.size,
            autoUploadOnSelect = local.autoUploadOnSelect,
            isExtractingPhoto = local.isExtractingPhoto,
            lastAiNotice = local.lastAiNotice,
            isLiveAiEnabled = aiRepository.isLiveAiEnabled,
            snackbarMessage = local.snackbarMessage,
            errorMessage = local.errorMessage,
            inwardDraft = local.inwardDraft.copy(selectedCompanyId = defaultCompanyId)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun setAutoUploadOnSelect(enabled: Boolean) {
        transient.update { it.copy(autoUploadOnSelect = enabled) }
    }

    fun updateInwardDraft(transform: (InwardFormDraft) -> InwardFormDraft) {
        transient.update { it.copy(inwardDraft = transform(it.inwardDraft)) }
    }

    fun clearMessages() {
        transient.update { it.copy(snackbarMessage = null, errorMessage = null) }
    }

    fun dismissAiNotice() {
        transient.update { it.copy(lastAiNotice = null) }
    }

    fun handleSelectedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val autoSave = transient.value.autoUploadOnSelect
        val context = getApplication<Application>()

        viewModelScope.launch {
            transient.update { it.copy(isExtractingPhoto = true, errorMessage = null) }
            try {
                val results = mutableListOf<Pair<String?, ExtractedChallanResult>>()
                withContext(Dispatchers.IO) {
                    val today = DateUtils.todayFormatted()
                    uris.forEachIndexed { idx, uri ->
                        val localPath = PhotoStorageUtils.copyUriToInternalStorage(context, uri)
                        val extracted = aiRepository.extractChallanFromPhoto(
                            fileName = "${uri.lastPathSegment ?: "photo"}_$idx",
                            todayFormatted = today
                        )
                        results.add(localPath to extracted)
                    }
                }

                if (autoSave) {
                    var savedCount = 0
                    results.forEach { (localPath, ext) ->
                        val res = repository.addInwardWithAutoCompany(
                            companyName = ext.companyName,
                            address = ext.address,
                            gstin = ext.gstin,
                            challanNo = ext.challanNo,
                            dateFormatted = ext.dateFormatted,
                            partNoAndDesc = ext.partNoAndDesc,
                            quantity = ext.quantity,
                            remarks = ext.remarks,
                            photoUri = localPath,
                            isAiExtracted = true
                        )
                        if (res.isSuccess) savedCount++
                    }
                    val first = results.first().second
                    transient.update {
                        it.copy(
                            isExtractingPhoto = false,
                            lastAiNotice = if (first.isPlaceholder) {
                                "Sample AI preview auto-saved $savedCount challan(s). Enable Firebase for live Gemini OCR extraction."
                            } else {
                                "Auto-saved $savedCount challan(s) from photo."
                            },
                            snackbarMessage = "Auto-saved $savedCount inward challan(s)!"
                        )
                    }
                } else {
                    val (localPath, ext) = results.first()
                    val company = withContext(Dispatchers.IO) {
                        repository.getOrCreateCompany(
                            name = ext.companyName,
                            address = ext.address,
                            gstin = ext.gstin,
                            sourceNote = "Extracted from Challan Photo"
                        )
                    }
                    transient.update {
                        it.copy(
                            isExtractingPhoto = false,
                            inwardDraft = InwardFormDraft(
                                selectedCompanyId = company.id,
                                challanNo = ext.challanNo,
                                dateFormatted = ext.dateFormatted,
                                partNoAndDesc = ext.partNoAndDesc,
                                quantityText = ext.quantity.toString(),
                                remarks = ext.remarks,
                                attachedPhotoPath = localPath,
                                isAiExtracted = true
                            ),
                            lastAiNotice = if (ext.isPlaceholder) {
                                "Form filled with sample AI preview (requires Firebase for live Gemini OCR). Review & tap Save."
                            } else {
                                "Challan details extracted. Review & tap Save."
                            },
                            snackbarMessage = "Photo attached & form filled for review"
                        )
                    }
                }
            } catch (e: Exception) {
                transient.update {
                    it.copy(
                        isExtractingPhoto = false,
                        errorMessage = e.localizedMessage ?: "Failed to process selected photo."
                    )
                }
            }
        }
    }

    fun saveInwardDraft() {
        val draft = uiState.value.inwardDraft
        val companyId = draft.selectedCompanyId
        val qty = draft.quantityText.trim().toIntOrNull()
        when {
            companyId == null -> {
                transient.update { it.copy(errorMessage = "Please select or add a company first.") }
                return
            }
            draft.challanNo.isBlank() -> {
                transient.update { it.copy(errorMessage = "Enter Inward Challan No.") }
                return
            }
            draft.partNoAndDesc.isBlank() -> {
                transient.update { it.copy(errorMessage = "Enter Maal / Part No. & Description.") }
                return
            }
            qty == null || qty <= 0 -> {
                transient.update { it.copy(errorMessage = "Enter a valid quantity greater than 0.") }
                return
            }
        }

        viewModelScope.launch {
            val result = repository.addInwardChallan(
                companyId = companyId,
                challanNo = draft.challanNo,
                dateFormatted = draft.dateFormatted,
                partNoAndDesc = draft.partNoAndDesc,
                quantity = qty,
                remarks = draft.remarks,
                photoUri = draft.attachedPhotoPath,
                isAiExtracted = draft.isAiExtracted
            )
            result.onSuccess {
                transient.update {
                    it.copy(
                        inwardDraft = InwardFormDraft(selectedCompanyId = companyId),
                        snackbarMessage = "Inward Challan saved (${draft.challanNo.trim()})"
                    )
                }
            }.onFailure { err ->
                transient.update { it.copy(errorMessage = err.localizedMessage ?: "Save failed.") }
            }
        }
    }

    fun addCompany(name: String, address: String, gstin: String, onSuccess: (CompanyEntity) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addCompany(name, address, gstin)
            result.onSuccess { company ->
                transient.update {
                    it.copy(
                        inwardDraft = it.inwardDraft.copy(selectedCompanyId = company.id),
                        snackbarMessage = "Added company: ${company.name}"
                    )
                }
                onSuccess(company)
            }.onFailure { err ->
                transient.update { it.copy(errorMessage = err.localizedMessage ?: "Could not add company.") }
            }
        }
    }

    fun deleteInwardChallan(id: Long) {
        viewModelScope.launch {
            repository.deleteInwardChallan(id)
            transient.update { it.copy(snackbarMessage = "Inward challan deleted") }
        }
    }

    fun createOutwardDispatch(
        companyId: Long,
        dateFormatted: String,
        vehicleNo: String,
        remarks: String,
        lines: List<OutwardLineDraft>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.createOutwardDispatch(
                companyId = companyId,
                dateFormatted = dateFormatted,
                vehicleNo = vehicleNo,
                remarks = remarks,
                lines = lines
            )
            result.onSuccess { dispatchNo ->
                transient.update {
                    it.copy(snackbarMessage = "Outward Dispatch #$dispatchNo created!")
                }
                onSuccess()
            }.onFailure { err ->
                transient.update { it.copy(errorMessage = err.localizedMessage ?: "Dispatch failed.") }
            }
        }
    }

    fun deleteOutwardDispatch(id: Long) {
        viewModelScope.launch {
            repository.deleteOutwardDispatch(id)
            transient.update { it.copy(snackbarMessage = "Outward dispatch deleted & stock restored") }
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            transient.update { it.copy(snackbarMessage = "Sample data restored (552 In / 188 Out / 364 Pending)") }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            transient.update {
                it.copy(
                    inwardDraft = InwardFormDraft(),
                    snackbarMessage = "All local challan records cleared"
                )
            }
        }
    }

    fun postMessage(msg: String) {
        transient.update { it.copy(snackbarMessage = msg) }
    }

    fun postError(msg: String) {
        transient.update { it.copy(errorMessage = msg) }
    }
}
