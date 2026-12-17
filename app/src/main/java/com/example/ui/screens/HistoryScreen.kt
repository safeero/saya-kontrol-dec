package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.MeterDashboardUiState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.GridStroke
import com.example.ui.theme.GridStrokeStrong
import com.example.ui.theme.IndustrialAmber
import com.example.ui.theme.PureWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    uiState: MeterDashboardUiState,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = uiState.strings
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.historyTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                if (uiState.recentEvents.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearHistory,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("clear_history_button"),
                        border = BorderStroke(1.dp, GridStrokeStrong)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = AlertRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.clearHistoryBtn, color = PureWhite)
                    }
                }
            }
        }

        if (uiState.recentEvents.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GridStroke)
                ) {
                    Text(
                        text = strings.noHistoryDesc,
                        style = MaterialTheme.typography.bodyLarge,
                        color = CrispSilver,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(uiState.recentEvents, key = { it.id }) { event ->
                val (label, color, icon) = when (event.action) {
                    "POWER_ON" -> Triple(strings.eventPowerOn, ElectricGreen, Icons.Filled.PowerSettingsNew)
                    "POWER_OFF" -> Triple(strings.eventPowerOff, AlertRed, Icons.Filled.PowerSettingsNew)
                    "SESSION_PAUSE" -> Triple(strings.eventSessionPause, IndustrialAmber, Icons.Filled.Pause)
                    "SESSION_RESUME" -> Triple(strings.eventSessionResume, ElectricCyan, Icons.Filled.PlayArrow)
                    else -> Triple(strings.eventSessionReset, CrispSilver, Icons.Filled.Refresh)
                }
                val sourceLabel = if (event.source == "TEST_BENCH") strings.sourceTestBench else strings.sourceBleGatt

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CarbonSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GridStroke)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${event.meterAlias} • $sourceLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrispSilver
                                )
                            }
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = dateFormatter.format(Date(event.timestampMs)),
                                style = MaterialTheme.typography.labelMedium,
                                color = CrispSilver
                            )
                        }
                    }
                }
            }
        }
    }
}
