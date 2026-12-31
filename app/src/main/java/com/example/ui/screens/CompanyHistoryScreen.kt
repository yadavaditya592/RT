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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.CompanyLedgerUi
import com.example.ui.MainUiState
import com.example.ui.components.AddCompanyDialog
import com.example.ui.components.ItemLookupCard
import com.example.ui.components.ScreenTitleHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmberText
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueSoft
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.CsvExportUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyHistoryScreen(
    uiState: MainUiState,
    onNavigateToInward: () -> Unit,
    onNavigateToOutward: () -> Unit,
    onAddCompany: (name: String, address: String, gstin: String) -> Unit,
    onPostMessage: (String) -> Unit,
    onShowError: (String) -> Unit
) {
    val context = LocalContext.current
    var lookupQuery by rememberSaveable { mutableStateOf("") }
    var selectedLedger by remember { mutableStateOf<CompanyLedgerUi?>(null) }
    var showAddCompanyDialog by remember { mutableStateOf(false) }

    val lookupSummary = uiState.lookupItem(lookupQuery)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            ScreenTitleHeader(
                title = "Company History (Ledger)",
                subtitle = "Inward vs Outward totals, Item Lookup & CSV export",
                onAddInwardClick = onNavigateToInward,
                onOutwardDispatchClick = onNavigateToOutward,
                trailingAction = {
                    IconButton(
                        onClick = {
                            CsvExportUtils.shareLedgerCsv(
                                context = context,
                                companies = uiState.companies,
                                inwards = uiState.inwards,
                                outwards = uiState.outwards
                            ).onSuccess {
                                onPostMessage("CSV ledger exported")
                            }.onFailure {
                                onShowError(it.localizedMessage ?: "CSV export failed")
                            }
                        },
                        modifier = Modifier.testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Export CSV",
                            tint = RoyalBlue
                        )
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showAddCompanyDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Company", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        CsvExportUtils.shareLedgerCsv(
                            context = context,
                            companies = uiState.companies,
                            inwards = uiState.inwards,
                            outwards = uiState.outwards
                        ).onSuccess {
                            onPostMessage("CSV ledger ready to share")
                        }.onFailure {
                            onShowError(it.localizedMessage ?: "CSV export failed")
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        items(uiState.companyLedgers, key = { it.company.id }) { ledger ->
            CompanyLedgerCard(
                ledger = ledger,
                onClick = { selectedLedger = ledger },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            ItemLookupCard(
                query = lookupQuery,
                onQueryChange = { lookupQuery = it },
                summary = lookupSummary,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    if (showAddCompanyDialog) {
        AddCompanyDialog(
            onDismiss = { showAddCompanyDialog = false },
            onSave = onAddCompany
        )
    }

    selectedLedger?.let { ledger ->
        val compInwards = remember(uiState.inwards, ledger.company.id) {
            uiState.inwards.filter { it.entity.companyId == ledger.company.id }
        }
        val compOutwards = remember(uiState.outwards, ledger.company.id) {
            uiState.outwards.filter { it.entity.companyId == ledger.company.id }
        }

        ModalBottomSheet(
            onDismissRequest = { selectedLedger = null },
            containerColor = Color.White
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = ledger.company.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    if (ledger.company.gstin.isNotBlank()) {
                        Text(
                            text = "GSTIN: ${ledger.company.gstin}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalBlue
                        )
                    }
                    if (ledger.company.address.isNotBlank()) {
                        Text(
                            text = ledger.company.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(
                            text = "In: +${ledger.totalInward}",
                            backgroundColor = EmeraldSoft,
                            contentColor = EmeraldPrimary
                        )
                        StatusPill(
                            text = "Out: -${ledger.totalOutward}",
                            backgroundColor = RoyalBlueSoft,
                            contentColor = RoyalBlue
                        )
                        StatusPill(
                            text = "Bal: ${ledger.balance}",
                            backgroundColor = AmberSoft,
                            contentColor = AmberText,
                            borderColor = AmberBorder
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Inward Challans (${compInwards.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                items(compInwards, key = { "in_${it.entity.id}" }) { item ->
                    Surface(
                        color = SurfaceSubtle,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${item.entity.challanNo} • ${item.entity.dateFormatted}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = item.entity.partNoAndDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("+${item.entity.quantity}", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                                Text("Bal: ${item.availableQty}", style = MaterialTheme.typography.bodySmall, color = AmberText)
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Outward Dispatches (${compOutwards.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                if (compOutwards.isEmpty()) {
                    item {
                        Text(
                            text = "No outward dispatches recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                } else {
                    items(compOutwards, key = { "out_${it.entity.id}" }) { disp ->
                        Surface(
                            color = SurfaceSubtle,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Dispatch #${disp.entity.dispatchNumber} • ${disp.entity.dateFormatted}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = disp.entity.vehicleNo.ifBlank { "No vehicle entered" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                Text(
                                    text = "-${disp.totalQty} Pcs",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompanyLedgerCard(
    ledger: CompanyLedgerUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ledger.company.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ledger.company.sourceNote.ifBlank {
                            ledger.company.address.ifBlank { "No address added" }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                StatusPill(
                    text = "Balance: ${ledger.balance}",
                    backgroundColor = AmberSoft,
                    contentColor = AmberText,
                    borderColor = AmberBorder
                )
            }

            Spacer(Modifier.height(14.dp))

            // Rounded progress bar: Outward / Total Inward
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFEFF3F8))
            ) {
                if (ledger.progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(ledger.progress)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(RoyalBlue, EmeraldPrimary)
                                )
                            )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Total Inward: ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "+${ledger.totalInward}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Total Outward: ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "-${ledger.totalOutward}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalBlue
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Balance: ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "${ledger.balance}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}
