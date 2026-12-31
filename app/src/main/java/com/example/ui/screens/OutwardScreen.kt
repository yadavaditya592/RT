package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OutwardLineDraft
import com.example.ui.InwardChallanUi
import com.example.ui.MainUiState
import com.example.ui.OutwardDispatchUi
import com.example.ui.components.CompanyDropdownField
import com.example.ui.components.DatePickerField
import com.example.ui.components.ScreenTitleHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBorder
import com.example.ui.theme.RoyalBlueDark
import com.example.ui.theme.RoyalBlueSoft
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

private data class DispatchRowDraft(
    val key: Int,
    val inwardChallanId: Long? = null,
    val quantityText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutwardScreen(
    uiState: MainUiState,
    onNavigateToInward: () -> Unit,
    onCreateDispatch: (
        companyId: Long,
        dateFormatted: String,
        vehicleNo: String,
        remarks: String,
        lines: List<OutwardLineDraft>,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteDispatch: (Long) -> Unit,
    onShowError: (String) -> Unit
) {
    var selectedCompanyId by rememberSaveable { mutableStateOf<Long?>(null) }
    var dateFormatted by rememberSaveable { mutableStateOf(DateUtils.todayFormatted()) }
    var vehicleNo by rememberSaveable { mutableStateOf("") }
    var remarks by rememberSaveable { mutableStateOf("") }
    var combineMultiple by remember { mutableStateOf(false) }
    var nextRowKey by remember { mutableStateOf(2) }
    var rows by remember { mutableStateOf(listOf(DispatchRowDraft(key = 1))) }
    var historySearch by rememberSaveable { mutableStateOf("") }
    var pendingDeleteDispatch by remember { mutableStateOf<OutwardDispatchUi?>(null) }

    // Default company to first company
    LaunchedEffect(uiState.companies) {
        if (selectedCompanyId == null || uiState.companies.none { it.id == selectedCompanyId }) {
            selectedCompanyId = uiState.companies.firstOrNull()?.id
        }
    }

    val selectedCompany = uiState.companies.firstOrNull { it.id == selectedCompanyId }
    val nextDispatchNumber = uiState.nextDispatchNo(selectedCompanyId)

    val openInwardsForCompany = remember(uiState.inwards, selectedCompanyId) {
        uiState.inwards.filter {
            it.entity.companyId == selectedCompanyId && it.availableQty > 0
        }
    }

    // Keep row #1 pointed at an open challan for this company when switching companies
    LaunchedEffect(selectedCompanyId, openInwardsForCompany) {
        val currentIds = openInwardsForCompany.map { it.entity.id }.toSet()
        rows = rows.mapIndexed { idx, row ->
            if (row.inwardChallanId != null && row.inwardChallanId in currentIds) {
                row
            } else if (idx == 0) {
                val firstOpen = openInwardsForCompany.firstOrNull()
                DispatchRowDraft(
                    key = row.key,
                    inwardChallanId = firstOpen?.entity?.id,
                    quantityText = ""
                )
            } else {
                row.copy(inwardChallanId = null, quantityText = "")
            }
        }
    }

    val filteredHistory = remember(uiState.outwards, historySearch) {
        val q = historySearch.trim().lowercase()
        uiState.outwards.filter { d ->
            q.isEmpty() ||
                d.entity.companyName.lowercase().contains(q) ||
                d.entity.vehicleNo.lowercase().contains(q) ||
                "#${d.entity.dispatchNumber}".contains(q) ||
                d.lineItems.any {
                    it.inwardChallanNo.lowercase().contains(q) ||
                        it.partNoAndDesc.lowercase().contains(q)
                }
        }
    }

    val totalDraftQty = rows.sumOf { it.quantityText.toIntOrNull() ?: 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            ScreenTitleHeader(
                title = "Outward Dispatch",
                subtitle = "Per-company auto challan numbering starting at #1",
                onAddInwardClick = onNavigateToInward,
                onOutwardDispatchClick = {}
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SectionCard {
                    Text(
                        text = "Create Outward Dispatch",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Defaults to 1 inward challan row. Use the toggle below the rows only when combining 2 or more challans.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    StatusPill(
                        text = "Auto: #$nextDispatchNumber • ${selectedCompany?.name ?: "Select Company"}",
                        backgroundColor = RoyalBlueSoft,
                        contentColor = RoyalBlueDark,
                        borderColor = RoyalBlueBorder
                    )

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "1. DISPATCH DETAILS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    CompanyDropdownField(
                        label = "Company *",
                        companies = uiState.companies,
                        selectedCompanyId = selectedCompanyId,
                        onSelectCompany = { comp ->
                            selectedCompanyId = comp.id
                            combineMultiple = false
                            rows = listOf(DispatchRowDraft(key = nextRowKey++))
                        }
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Auto Outward Challan No.",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Surface(
                        color = RoyalBlueSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalBlueBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = nextDispatchNumber.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalBlueDark,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    DatePickerField(
                        label = "Date *",
                        dateFormatted = dateFormatted,
                        onDateSelected = { dateFormatted = it }
                    )

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Vehicle No.",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    OutlinedTextField(
                        value = vehicleNo,
                        onValueChange = { vehicleNo = it.uppercase() },
                        placeholder = { Text("E.G., JH05AB9993", color = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("outward_vehicle_input")
                    )

                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "2. INWARD CHALLAN ITEM(S)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    if (openInwardsForCompany.isEmpty()) {
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "No pending inward challans available for ${selectedCompany?.name ?: "this company"}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = onNavigateToInward) {
                                    Text("+ Add Inward Challan", color = RoyalBlue)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            rows.forEachIndexed { index, row ->
                                val chosenChallan = openInwardsForCompany.firstOrNull {
                                    it.entity.id == row.inwardChallanId
                                }
                                OutwardChallanRowEditor(
                                    rowIndex = index + 1,
                                    row = row,
                                    openChallans = openInwardsForCompany,
                                    selectedChallan = chosenChallan,
                                    canRemove = rows.size > 1,
                                    onSelectChallan = { challan ->
                                        rows = rows.map {
                                            if (it.key == row.key) it.copy(inwardChallanId = challan.entity.id) else it
                                        }
                                    },
                                    onQuantityChange = { qtyText ->
                                        if (qtyText.all { it.isDigit() }) {
                                            rows = rows.map {
                                                if (it.key == row.key) it.copy(quantityText = qtyText) else it
                                            }
                                        }
                                    },
                                    onFillMax = {
                                        val max = chosenChallan?.availableQty ?: 0
                                        rows = rows.map {
                                            if (it.key == row.key) it.copy(quantityText = max.toString()) else it
                                        }
                                    },
                                    onRemove = {
                                        rows = rows.filterNot { it.key == row.key }
                                    }
                                )
                            }
                        }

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
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Combine multiple challans",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Switch(
                                    checked = combineMultiple,
                                    onCheckedChange = { enabled ->
                                        combineMultiple = enabled
                                        if (!enabled && rows.size > 1) {
                                            rows = listOf(rows.first())
                                        } else if (enabled && rows.size == 1 && openInwardsForCompany.size > 1) {
                                            val second = openInwardsForCompany.firstOrNull {
                                                it.entity.id != rows.first().inwardChallanId
                                            }
                                            rows = rows + DispatchRowDraft(
                                                key = nextRowKey++,
                                                inwardChallanId = second?.entity?.id
                                            )
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue)
                                )
                            }
                        }

                        if (combineMultiple) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val usedIds = rows.mapNotNull { it.inwardChallanId }.toSet()
                                    val nextCandidate = openInwardsForCompany.firstOrNull { it.entity.id !in usedIds }
                                    rows = rows + DispatchRowDraft(
                                        key = nextRowKey++,
                                        inwardChallanId = nextCandidate?.entity?.id
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Another Inward Challan Row")
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Dispatch Remarks (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Dispatch",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            Text(
                                text = "$totalDraftQty Pcs",
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalBlue
                            )
                        }
                        Button(
                            onClick = {
                                val compId = selectedCompanyId
                                if (compId == null) {
                                    onShowError("Select a company first.")
                                    return@Button
                                }
                                val drafts = rows.mapNotNull { row ->
                                    val challanId = row.inwardChallanId ?: return@mapNotNull null
                                    val qty = row.quantityText.toIntOrNull() ?: 0
                                    if (qty > 0) OutwardLineDraft(challanId, qty) else null
                                }
                                if (drafts.isEmpty()) {
                                    onShowError("Enter a dispatch quantity greater than 0.")
                                    return@Button
                                }
                                onCreateDispatch(
                                    compId,
                                    dateFormatted,
                                    vehicleNo,
                                    remarks,
                                    drafts
                                ) {
                                    vehicleNo = ""
                                    remarks = ""
                                    combineMultiple = false
                                    rows = listOf(DispatchRowDraft(key = nextRowKey++))
                                }
                            },
                            enabled = openInwardsForCompany.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("create_outward_dispatch_button")
                        ) {
                            Text("Save Dispatch #$nextDispatchNumber", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Dispatch History Header
                SectionCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Dispatch History (${filteredHistory.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = historySearch,
                        onValueChange = { historySearch = it },
                        placeholder = {
                            Text(
                                text = "Search dispatch #, vehicle, company, or part...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted)
                        },
                        trailingIcon = {
                            if (historySearch.isNotEmpty()) {
                                IconButton(onClick = { historySearch = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = TextMuted, modifier = Modifier.size(18.dp))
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
                }
            }
        }

        items(filteredHistory, key = { it.entity.id }) { dispatch ->
            OutwardHistoryCard(
                dispatch = dispatch,
                onDeleteClick = { pendingDeleteDispatch = dispatch },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }
    }

    pendingDeleteDispatch?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDispatch = null },
            containerColor = Color.White,
            title = { Text("Delete Dispatch #${target.entity.dispatchNumber}?") },
            text = {
                Text("Deleting this outward dispatch for ${target.entity.companyName} will restore ${target.totalQty} pcs back to pending balance.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDispatch(target.entity.id)
                        pendingDeleteDispatch = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError)
                ) {
                    Text("Delete & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDispatch = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutwardChallanRowEditor(
    rowIndex: Int,
    row: DispatchRowDraft,
    openChallans: List<InwardChallanUi>,
    selectedChallan: InwardChallanUi?,
    canRemove: Boolean,
    onSelectChallan: (InwardChallanUi) -> Unit,
    onQuantityChange: (String) -> Unit,
    onFillMax: () -> Unit,
    onRemove: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        color = SurfaceSubtle,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Inward Challan Row #$rowIndex",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedChallan != null) {
                        StatusPill(
                            text = "Available: ${selectedChallan.availableQty} Pcs",
                            backgroundColor = AmberSoft,
                            contentColor = AmberText,
                            borderColor = AmberBorder
                        )
                    }
                    if (canRemove) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove row",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Select Inward Challan",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selectedChallan?.let {
                        "#${it.entity.challanNo} — ${it.entity.partNoAndDesc}"
                    } ?: "Choose Challan",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = Color.White
                ) {
                    openChallans.forEach { challan ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = "#${challan.entity.challanNo} • ${challan.entity.partNoAndDesc}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Date: ${challan.entity.dateFormatted} • Available: ${challan.availableQty} / ${challan.entity.quantity} pcs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberText
                                    )
                                }
                            },
                            onClick = {
                                onSelectChallan(challan)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = row.quantityText,
                    onValueChange = onQuantityChange,
                    label = { Text("Dispatch Qty (Pcs) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = (row.quantityText.toIntOrNull() ?: 0) > (selectedChallan?.availableQty ?: Int.MAX_VALUE),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = RoyalBlue
                    ),
                    modifier = Modifier.weight(1f)
                )
                if (selectedChallan != null) {
                    Surface(
                        color = RoyalBlueSoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalBlueBorder),
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onFillMax() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "Max",
                                style = MaterialTheme.typography.labelLarge,
                                color = RoyalBlueDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OutwardHistoryCard(
    dispatch: OutwardDispatchUi,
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
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(
                        text = "#${dispatch.entity.dispatchNumber}",
                        backgroundColor = RoyalBlueSoft,
                        contentColor = RoyalBlueDark,
                        borderColor = RoyalBlueBorder
                    )
                    Text(
                        text = dispatch.entity.companyName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete outward dispatch",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateUtils.compactDate(dispatch.entity.dateFormatted),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (dispatch.entity.vehicleNo.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = dispatch.entity.vehicleNo,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            dispatch.lineItems.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ref #${line.inwardChallanNo} • ${line.partNoAndDesc}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "-${line.quantityDispatched} Pcs",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dispatch.entity.remarks.ifBlank { "Dispatched after job work" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = "Total: ${dispatch.totalQty} Pcs",
                    backgroundColor = EmeraldSoft,
                    contentColor = EmeraldPrimary
                )
            }
        }
    }
}
