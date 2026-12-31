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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MainUiState
import com.example.ui.components.ItemLookupCard
import com.example.ui.components.ScreenTitleHeader
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPrimary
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

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onNavigateToInward: () -> Unit,
    onNavigateToOutward: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    var lookupQuery by rememberSaveable { mutableStateOf("") }
    val lookupSummary = uiState.lookupItem(lookupQuery)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            ScreenTitleHeader(
                title = "R. T. ENGINEERING — Dashboard",
                subtitle = "Job Work & Challan Management",
                onAddInwardClick = onNavigateToInward,
                onOutwardDispatchClick = onNavigateToOutward
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    KpiCard(
                        title = "TOTAL INWARD\nQTY",
                        value = uiState.totalInwardQty.toString(),
                        subtitle = "${uiState.totalInwardCount} inward\nchallans",
                        valueColor = EmeraldPrimary,
                        icon = Icons.Outlined.Download,
                        iconTint = EmeraldPrimary,
                        iconBg = EmeraldSoft,
                        onClick = onNavigateToInward,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "TOTAL\nOUTWARD QTY",
                        value = uiState.totalOutwardQty.toString(),
                        subtitle = "Dispatched after\njob work",
                        valueColor = RoyalBlue,
                        icon = Icons.Outlined.LocalShipping,
                        iconTint = RoyalBlue,
                        iconBg = RoyalBlueSoft,
                        onClick = onNavigateToOutward,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    KpiCard(
                        title = "PENDING\nBALANCE",
                        value = uiState.pendingBalance.toString(),
                        subtitle = "Available to\ndispatch",
                        valueColor = AmberPrimary,
                        icon = Icons.Outlined.Schedule,
                        iconTint = AmberPrimary,
                        iconBg = AmberSoft,
                        onClick = onNavigateToHistory,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "TOTAL\nDISPATCHES",
                        value = uiState.totalDispatchCount.toString(),
                        subtitle = "Per-company #1\ncounters",
                        valueColor = TextPrimary,
                        icon = Icons.Outlined.Description,
                        iconTint = TextPrimary,
                        iconBg = SurfaceSubtle,
                        onClick = onNavigateToOutward,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))

                ItemLookupCard(
                    query = lookupQuery,
                    onQueryChange = { lookupQuery = it },
                    summary = lookupSummary
                )

                // Recent Inward Activity snapshot
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Inward Challans",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigateToInward() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val recent = uiState.inwards.take(3)
                    if (recent.isEmpty()) {
                        Text(
                            text = "No inward challans yet. Tap '+ Inward Challan' to add your first entry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            recent.forEach { item ->
                                Surface(
                                    color = SurfaceSubtle,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToInward() }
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
                                                text = item.entity.companyName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = item.entity.partNoAndDesc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "#${item.entity.challanNo} • ${item.entity.dateFormatted}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextMuted
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            StatusPill(
                                                text = "+${item.entity.quantity} Pcs",
                                                backgroundColor = EmeraldSoft,
                                                contentColor = EmeraldPrimary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Bal: ${item.availableQty}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    lineHeight = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                fontSize = 32.sp,
                color = valueColor
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                lineHeight = 17.sp
            )
        }
    }
}
