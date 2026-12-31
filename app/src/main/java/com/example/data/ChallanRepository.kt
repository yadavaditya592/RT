package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

data class OutwardLineDraft(
    val inwardChallanId: Long,
    val quantity: Int
)

class ChallanRepository(private val db: AppDatabase) {
    private val companyDao = db.companyDao()
    private val inwardDao = db.inwardChallanDao()
    private val outwardDao = db.outwardDispatchDao()

    val companies: Flow<List<CompanyEntity>> = companyDao.observeAll()
    val inwardChallans: Flow<List<InwardChallanEntity>> = inwardDao.observeAll()
    val outwardDispatches: Flow<List<OutwardDispatchEntity>> = outwardDao.observeAll()
    val outwardLineItems: Flow<List<OutwardLineItemEntity>> = outwardDao.observeAllLineItems()

    suspend fun ensureSeeded() {
        SampleDataSeeder.seedIfEmpty(db)
    }

    suspend fun getOrCreateCompany(
        name: String,
        address: String = "",
        gstin: String = "",
        sourceNote: String = "Manual Entry"
    ): CompanyEntity {
        val cleanName = name.trim()
        val existing = companyDao.findByName(cleanName)
        if (existing != null) {
            if ((existing.gstin.isBlank() && gstin.isNotBlank()) ||
                (existing.address.isBlank() && address.isNotBlank())
            ) {
                val updated = existing.copy(
                    gstin = existing.gstin.ifBlank { gstin.trim() },
                    address = existing.address.ifBlank { address.trim() }
                )
                companyDao.update(updated)
                return updated
            }
            return existing
        }
        val entity = CompanyEntity(
            name = cleanName,
            address = address.trim(),
            gstin = gstin.trim(),
            sourceNote = sourceNote.ifBlank { address.trim().ifBlank { "Manual Entry" } }
        )
        val newId = companyDao.insert(entity)
        return entity.copy(id = newId)
    }

    suspend fun addCompany(
        name: String,
        address: String,
        gstin: String
    ): Result<CompanyEntity> = runCatching {
        require(name.trim().isNotEmpty()) { "Company name is required" }
        val existing = companyDao.findByName(name.trim())
        if (existing != null) {
            error("Company '${existing.name}' already exists")
        }
        val entity = CompanyEntity(
            name = name.trim(),
            address = address.trim(),
            gstin = gstin.trim(),
            sourceNote = address.trim().ifBlank { "Manual Entry" }
        )
        val id = companyDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun addInwardChallan(
        companyId: Long,
        challanNo: String,
        dateFormatted: String,
        partNoAndDesc: String,
        quantity: Int,
        remarks: String,
        photoUri: String?,
        isAiExtracted: Boolean
    ): Result<Long> = runCatching {
        require(challanNo.trim().isNotEmpty()) { "Challan number is required" }
        require(partNoAndDesc.trim().isNotEmpty()) { "Part number & description is required" }
        require(quantity > 0) { "Quantity must be greater than 0" }
        val company = companyDao.findById(companyId) ?: error("Selected company not found")
        inwardDao.insert(
            InwardChallanEntity(
                companyId = company.id,
                companyName = company.name,
                challanNo = challanNo.trim(),
                dateFormatted = dateFormatted.trim(),
                partNoAndDesc = partNoAndDesc.trim(),
                quantity = quantity,
                remarks = remarks.trim(),
                photoUri = photoUri,
                isAiExtracted = isAiExtracted
            )
        )
    }

    suspend fun addInwardWithAutoCompany(
        companyName: String,
        address: String,
        gstin: String,
        challanNo: String,
        dateFormatted: String,
        partNoAndDesc: String,
        quantity: Int,
        remarks: String,
        photoUri: String?,
        isAiExtracted: Boolean
    ): Result<Long> = runCatching {
        require(companyName.trim().isNotEmpty()) { "Company name is required" }
        require(challanNo.trim().isNotEmpty()) { "Challan number is required" }
        require(partNoAndDesc.trim().isNotEmpty()) { "Part number & description is required" }
        require(quantity > 0) { "Quantity must be greater than 0" }
        db.withTransaction {
            val company = getOrCreateCompany(
                name = companyName,
                address = address,
                gstin = gstin,
                sourceNote = if (isAiExtracted) "Extracted from Challan Photo" else address
            )
            inwardDao.insert(
                InwardChallanEntity(
                    companyId = company.id,
                    companyName = company.name,
                    challanNo = challanNo.trim(),
                    dateFormatted = dateFormatted.trim(),
                    partNoAndDesc = partNoAndDesc.trim(),
                    quantity = quantity,
                    remarks = remarks.trim(),
                    photoUri = photoUri,
                    isAiExtracted = isAiExtracted
                )
            )
        }
    }

    suspend fun deleteInwardChallan(id: Long) {
        inwardDao.deleteById(id)
    }

    suspend fun createOutwardDispatch(
        companyId: Long,
        dateFormatted: String,
        vehicleNo: String,
        remarks: String,
        lines: List<OutwardLineDraft>
    ): Result<Int> = runCatching {
        require(lines.isNotEmpty()) { "Select at least one inward challan row" }
        db.withTransaction {
            val company = companyDao.findById(companyId) ?: error("Selected company not found")
            val mergedByInward = lines.groupBy { it.inwardChallanId }
                .mapValues { (_, list) -> list.sumOf { it.quantity } }

            val resolvedItems = mutableListOf<Pair<InwardChallanEntity, Int>>()
            for ((inwardId, requestedQty) in mergedByInward) {
                require(requestedQty > 0) { "Dispatch quantity must be greater than 0" }
                val inward = inwardDao.findById(inwardId) ?: error("Inward challan not found")
                val alreadyDispatched = outwardDao.getDispatchedQtyForInward(inwardId)
                val available = inward.quantity - alreadyDispatched
                if (requestedQty > available) {
                    error("Challan ${inward.challanNo} only has $available pcs available")
                }
                resolvedItems.add(inward to requestedQty)
            }

            val nextNo = outwardDao.getMaxDispatchNumber(company.id) + 1
            val dispatchId = outwardDao.insertDispatch(
                OutwardDispatchEntity(
                    companyId = company.id,
                    companyName = company.name,
                    dispatchNumber = nextNo,
                    dateFormatted = dateFormatted.trim(),
                    vehicleNo = vehicleNo.trim().uppercase(),
                    remarks = remarks.trim()
                )
            )
            outwardDao.insertLineItems(
                resolvedItems.map { (inward, qty) ->
                    OutwardLineItemEntity(
                        dispatchId = dispatchId,
                        inwardChallanId = inward.id,
                        inwardChallanNo = inward.challanNo,
                        partNoAndDesc = inward.partNoAndDesc,
                        quantityDispatched = qty
                    )
                }
            )
            nextNo
        }
    }

    suspend fun deleteOutwardDispatch(id: Long) {
        outwardDao.deleteDispatchById(id)
    }

    suspend fun deleteCompany(id: Long) {
        companyDao.deleteById(id)
    }

    suspend fun resetToSampleData() {
        SampleDataSeeder.resetToSampleData(db)
    }

    suspend fun clearAllData() {
        db.withTransaction {
            outwardDao.deleteAllDispatches()
            inwardDao.deleteAll()
            companyDao.deleteAll()
        }
    }
}
