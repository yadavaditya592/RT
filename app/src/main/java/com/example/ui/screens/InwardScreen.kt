package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.ui.InwardChallanUi
import com.example.ui.InwardFormDraft
import com.example.ui.MainUiState
import com.example.ui.components.AddCompanyDialog
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.CompanyDropdownField
import com.example.ui.components.DatePickerField
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.ScreenTitleHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueSoft
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.util.PhotoStorageUtils
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InwardScreen(
    uiState: MainUiState,
    onNavigateToOutward: () -> Unit,
    onToggleAutoUpload: (Boolean) -> Unit,
    onPhotosSelected: (List<Uri>) -> Unit,
    onUpdateDraft: ((InwardFormDraft) -> InwardFormDraft) -> Unit,
    onSaveInward: () -> Unit,
    onAddCompany: (name: String, address: String, gstin: String) -> Unit,
    onDeleteInward: (Long) -> Unit,
    onDismissAiNotice: () -> Unit,
    onShowError: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filterCompanyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var showAddCompanyDialog by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDeleteChallan by remember { mutableStateOf<InwardChallanUi?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPhotosSelected(uris)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onPhotosSelected(listOf(uri))
        }
        pendingCameraUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val (uri, _) = PhotoStorageUtils.createCameraOutputUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } catch (e: Exception) {
                onShowError(e.localizedMessage ?: "Unable to launch camera.")
            }
        } else {
            onShowError("Camera permission denied. You can still pick challan photos from gallery.")
        }
    }

    fun launchCamera() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            try {
                val (uri, _) = PhotoStorageUtils.createCameraOutputUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            } catch (e: Exception) {
                onShowError(e.localizedMessage ?: "Unable to launch camera.")
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val filteredInwards = remember(uiState.inwards, searchQuery, filterCompanyId) {
        val q = searchQuery.trim().lowercase()
        uiState.inwards.filter { item ->
            val matchesCompany = filterCompanyId == null || item.entity.companyId == filterCompanyId
            val matchesQuery = q.isEmpty() ||
                item.entity.challanNo.lowercase().contains(q) ||
                item.entity.partNoAndDesc.lowercase().contains(q) ||
                item.entity.companyName.lowercase().contains(q)
            matchesCompany && matchesQuery
        }
    }

    val draft = uiState.inwardDraft

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            ScreenTitleHeader(
                title = "Inward Challans",
                subtitle = "Manage incoming raw material & offline photo references",
                onAddInwardClick = {},
                onOutwardDispatchClick = onNavigateToOutward
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Add Inward Challan Card
                SectionCard {
                    Text(
                        text = "Add Inward Challan",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pick or snap challan photos for auto-extraction & instant save (with offline safe fallback)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )

                    if (uiState.lastAiNotice != null) {
                        Spacer(Modifier.height(12.dp))
                        AiNoticeBanner(
                            message = uiState.lastAiNotice,
                            onDismiss = onDismissAiNotice
                        )
                    } else if (!uiState.isLiveAiEnabled) {
                        Spacer(Modifier.height(12.dp))
                        AiNoticeBanner(
                            message = "AI OCR requires Firebase. Photo upload currently runs a sample preview you can edit & save offline."
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Dashed Photo-First Auto-Upload Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RoyalBlueSoft.copy(alpha = 0.55f))
                            .drawBehind {
                                drawRoundRect(
                                    color = RoyalBlueBorder,
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                    style = Stroke(
                                        width = 1.6.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                    )
                                )
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .clickable { showPhotoSourceSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isExtractingPhoto) {
                                    CircularProgressIndicator(
                                        color = RoyalBlue,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = "Snap or pick challan photo",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Photo-First Strict Auto-Upload",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(6.dp))
                                StatusPill(
                                    text = "Exact Company + GSTIN",
                                    backgroundColor = Color(0xFFDBEAFE),
                                    contentColor = RoyalBlue
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Pick 1+ challan photos. Auto-creates exact company & saves immediately without clicking Save.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onToggleAutoUpload(!uiState.autoUploadOnSelect) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 14.dp)
                                ) {
                                    Checkbox(
                                        checked = uiState.autoUploadOnSelect,
                                        onCheckedChange = onToggleAutoUpload,
                                        colors = CheckboxDefaults.colors(checkedColor = RoyalBlue)
                                    )
                                    Text(
                                        text = "Auto-Upload on Photo Select",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }

                            Button(
                                onClick = { showPhotoSourceSheet = true },
                                enabled = !uiState.isExtractingPhoto,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("select_snap_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (uiState.isExtractingPhoto) "Processing..." else "Select / Snap Photo(s)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    // Optional attached photo thumbnail when auto-upload is unchecked
                    if (draft.attachedPhotoPath != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = File(draft.attachedPhotoPath),
                                    contentDescription = "Attached challan photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            viewingPhoto = draft.attachedPhotoPath to "Draft Challan Photo"
                                        }
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Photo Attached",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Tap thumbnail to inspect",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onUpdateDraft { it.copy(attachedPhotoPath = null) } }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove attached photo",
                                        tint = TextMuted
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Manual / Editable Form Fields
                    CompanyDropdownField(
                        label = "Company *",
                        companies = uiState.companies,
                        selectedCompanyId = draft.selectedCompanyId,
                        onSelectCompany = { comp ->
                            onUpdateDraft { it.copy(selectedCompanyId = comp.id) }
                        },
                        onAddNewCompanyClick = { showAddCompanyDialog = true }
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Inward Challan No. *",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = draft.challanNo,
                        onValueChange = { value -> onUpdateDraft { it.copy(challanNo = value) } },
                        placeholder = { Text("e.g., AAC/26-27/115", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inward_challan_no_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    DatePickerField(
                        label = "Date *",
                        dateFormatted = draft.dateFormatted.ifBlank { DateUtils.todayFormatted() },
                        onDateSelected = { selected ->
                            onUpdateDraft { it.copy(dateFormatted = selected) }
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Maal / Part No. & Description *",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = draft.partNoAndDesc,
                        onValueChange = { value -> onUpdateDraft { it.copy(partNoAndDesc = value) } },
                        placeholder = { Text("e.g., R. A. Shaft 7901", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inward_part_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Quantity (Pcs) *",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = draft.quantityText,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() }) {
                                onUpdateDraft { it.copy(quantityText = value) }
                            }
                        },
                        placeholder = { Text("10", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inward_qty_input")
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Remarks (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = draft.remarks,
                        onValueChange = { value -> onUpdateDraft { it.copy(remarks = value) } },
                        placeholder = { Text("Any notes or batch info...", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = onSaveInward,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_inward_challan_button")
                        ) {
                            Text(
                                text = "Save Inward Challan",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Inward Challans List Header & Filter Card
                SectionCard(contentPadding = PaddingValues(0.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Inward Challans (${filteredInwards.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search by challan no., part no., or company...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search inward challans",
                                    tint = TextMuted
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Clear search",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalBlue,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                unfocusedContainerColor = SurfaceSubtle
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        CompanyDropdownField(
                            label = "",
                            companies = uiState.companies,
                            selectedCompanyId = filterCompanyId,
                            includeAllOption = true,
                            onSelectAll = { filterCompanyId = null },
                            onSelectCompany = { filterCompanyId = it.id }
                        )
                    }

                    HorizontalDivider(color = BorderLight)

                    if (filteredInwards.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No inward challans match your filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        items(filteredInwards, key = { it.entity.id }) { item ->
            InwardChallanListCard(
                item = item,
                onViewPhoto = { path ->
                    viewingPhoto = path to "Challan #${item.entity.challanNo}"
                },
                onDeleteClick = { pendingDeleteChallan = item },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }
    }

    if (showPhotoSourceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPhotoSourceSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select Challan Photo Source",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = if (uiState.autoUploadOnSelect) {
                        "Auto-Upload is ON: selected photo(s) will auto-save immediately."
                    } else {
                        "Auto-Upload is OFF: photo will pre-fill the form for review."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Button(
                    onClick = {
                        showPhotoSourceSheet = false
                        launchCamera()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Snap Photo with Camera", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        showPhotoSourceSheet = false
                        multiPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalBlueSoft,
                        contentColor = RoyalBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Choose 1+ Photos from Gallery", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showAddCompanyDialog) {
        AddCompanyDialog(
            onDismiss = { showAddCompanyDialog = false },
            onSave = { name, address, gstin -> onAddCompany(name, address, gstin) }
        )
    }

    viewingPhoto?.let { (path, title) ->
        PhotoViewerDialog(
            photoPath = path,
            title = title,
            onDismiss = { viewingPhoto = null }
        )
    }

    pendingDeleteChallan?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteChallan = null },
            containerColor = Color.White,
            title = { Text("Delete Inward Challan?") },
            text = {
                val extra = if (target.dispatchedQty > 0) {
                    "\n\nNote: ${target.dispatchedQty} pcs from this challan are linked to outward dispatches and those line items will also be removed."
                } else ""
                Text("Delete challan #${target.entity.challanNo} (${target.entity.companyName})?$extra")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteInward(target.entity.id)
                        pendingDeleteChallan = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteChallan = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun InwardChallanListCard(
    item: InwardChallanUi,
    onViewPhoto: (String) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = item.entity.challanNo,
                            backgroundColor = SurfaceSubtle,
                            contentColor = TextPrimary,
                            borderColor = BorderLight
                        )
                        if (item.entity.isAiExtracted) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Extracted from photo",
                                tint = RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = DateUtils.compactDate(item.entity.dateFormatted),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = item.entity.companyName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.entity.partNoAndDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete inward challan",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (item.entity.remarks.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = item.entity.remarks,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "In: ${item.entity.quantity} Pcs",
                        backgroundColor = EmeraldSoft,
                        contentColor = EmeraldPrimary
                    )
                    StatusPill(
                        text = if (item.availableQty == 0) "Completed" else "Bal: ${item.availableQty}",
                        backgroundColor = if (item.availableQty == 0) RoyalBlueSoft else AmberSoft,
                        contentColor = if (item.availableQty == 0) RoyalBlue else AmberText
                    )
                }

                if (item.entity.photoUri != null) {
                    Surface(
                        color = RoyalBlueSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onViewPhoto(item.entity.photoUri) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = "View challan photo",
                                tint = RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalBlue
                            )
                        }
                    }
                }
            }
        }
    }
}
