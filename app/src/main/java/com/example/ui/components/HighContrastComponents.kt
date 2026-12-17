package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.model.BleConnectionState
import com.example.model.MeterTelemetry
import com.example.model.TariffRates
import com.example.model.TurkishTariffPeriod
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrispSilver
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricGreenDim
import com.example.ui.theme.GridStroke
import com.example.ui.theme.GridStrokeStrong
import com.example.ui.theme.IndustrialAmber
import com.example.ui.theme.IndustrialAmberDim
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedDim
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateElevated
import java.util.Locale

@Composable
fun SayacTopBar(
    strings: AppStrings,
    connectionState: BleConnectionState,
    testBenchEnabled: Boolean,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CarbonSurface,
        border = BorderStroke(1.dp, GridStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ConnectionPulseDot(
                    isConnected = connectionState is BleConnectionState.Connected || testBenchEnabled,
                    isTestBench = testBenchEnabled
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = when {
                        testBenchEnabled -> strings.statusTestBenchBadge
                        connectionState is BleConnectionState.Connected -> "${strings.statusConnected} • ${connectionState.name}"
                        connectionState is BleConnectionState.Connecting -> strings.statusConnecting
                        connectionState is BleConnectionState.Scanning -> strings.statusScanning
                        else -> strings.statusDisconnected
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            testBenchEnabled -> IndustrialAmber
                            connectionState is BleConnectionState.Connected -> ElectricGreen
                            else -> CrispSilver
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onToggleLanguage,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("language_toggle_button"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, ElectricCyan),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ElectricCyanDim,
                    contentColor = PureWhite
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Translate,
                    contentDescription = strings.switchLanguageHint,
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.languageBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite
                )
            }
        }
    }
}

@Composable
private fun ConnectionPulseDot(isConnected: Boolean, isTestBench: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "ble_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isConnected) 0.35f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ble_alpha"
    )
    val dotColor = when {
        isTestBench -> IndustrialAmber
        isConnected -> ElectricGreen
        else -> AlertRed
    }
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(dotColor.copy(alpha = alpha))
            .border(1.5.dp, PureWhite.copy(alpha = 0.4f), CircleShape)
    )
}

@Composable
fun TestBenchBanner(
    strings: AppStrings,
    onDisableTestBench: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("test_bench_banner"),
        color = IndustrialAmberDim,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, IndustrialAmber)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Science,
                    contentDescription = strings.statusTestBenchBadge,
                    tint = IndustrialAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.statusTestBenchBanner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onDisableTestBench,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("disable_test_bench_button"),
                border = BorderStroke(1.dp, IndustrialAmber),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = strings.disableTestBenchButton,
                    style = MaterialTheme.typography.labelLarge,
                    color = IndustrialAmber
                )
            }
        }
    }
}

@Composable
fun MasterBreakerCard(
    strings: AppStrings,
    isRelayOn: Boolean,
    isOnline: Boolean,
    meterAlias: String,
    onRequestToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor by animateColorAsState(
        targetValue = if (isRelayOn) ElectricGreen else AlertRed,
        animationSpec = spring(),
        label = "relay_accent"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isRelayOn) ElectricGreenDim else AlertRedDim,
        animationSpec = spring(),
        label = "relay_bg"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(2.dp, accentColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meterAlias,
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isRelayOn) strings.powerOnLabel else strings.powerOffLabel,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Outlined.BluetoothConnected else Icons.Outlined.BluetoothDisabled,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = if (isRelayOn) strings.meterOnlineLoadOnNote else strings.meterOnlineLoadOffNote,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispSilver
            )

            Button(
                onClick = { onRequestToggle(!isRelayOn) },
                enabled = isOnline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("master_power_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRelayOn) AlertRed else ElectricGreen,
                    contentColor = if (isRelayOn) PureWhite else AsphaltBlack
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isRelayOn) strings.turnPowerOffAction else strings.turnPowerOnAction,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TelemetryGrid(
    strings: AppStrings,
    telemetry: MeterTelemetry,
    tariffRates: TariffRates,
    modifier: Modifier = Modifier
) {
    val estimatedCost = tariffRates.estimateTotalCostTry(
        t1Kwh = telemetry.t1Kwh,
        t2Kwh = telemetry.t2Kwh,
        t3Kwh = telemetry.t3Kwh
    ).let { tierCost ->
        if (tierCost > 0.0) tierCost else telemetry.totalKwh * tariffRates.t1TryPerKwh
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Primary Total kWh & Estimated TRY Bill Hero Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CarbonSurface),
            border = BorderStroke(1.5.dp, GridStrokeStrong)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.totalConsumptionLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    NumericValueRow(
                        value = formatNumber(telemetry.totalKwh, 2),
                        unit = "kWh",
                        valueColor = PureWhite,
                        fontSizeSp = 36
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.estBillLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispSilver
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    NumericValueRow(
                        value = formatNumber(estimatedCost, 2),
                        unit = strings.currencyUnit,
                        valueColor = IndustrialAmber,
                        fontSizeSp = 26
                    )
                }
            }
        }

        // 2x2 Grid: Voltage, Current, Power, Frequency
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCell(
                label = strings.voltageLabel,
                value = formatNumber(telemetry.voltageV, 1),
                unit = "V",
                accent = ElectricCyan,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = strings.currentLabel,
                value = formatNumber(telemetry.currentA, 2),
                unit = "A",
                accent = if (telemetry.isRelayOn) ElectricGreen else CrispSilver,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCell(
                label = strings.activePowerLabel,
                value = formatNumber(telemetry.powerW, 0),
                unit = "W",
                accent = if (telemetry.isRelayOn) IndustrialAmber else CrispSilver,
                modifier = Modifier.weight(1f)
            )
            MetricCell(
                label = strings.frequencyLabel,
                value = formatNumber(telemetry.frequencyHz, 2),
                unit = "Hz",
                accent = PureWhite,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.5.dp, GridStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            NumericValueRow(
                value = value,
                unit = unit,
                valueColor = accent,
                fontSizeSp = 28
            )
        }
    }
}

@Composable
fun NumericValueRow(
    value: String,
    unit: String,
    valueColor: Color,
    fontSizeSp: Int
) {
    // Keep numbers + units strictly LTR even inside RTL Arabic screens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp + 4).sp
                ),
                color = valueColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = unit,
                style = MaterialTheme.typography.labelLarge,
                color = CrispSilver,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
fun TurkishTariffCard(
    strings: AppStrings,
    activePeriod: TurkishTariffPeriod,
    telemetry: MeterTelemetry,
    tariffRates: TariffRates,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.5.dp, GridStroke)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = IndustrialAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.turkishTariffTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            TariffTierRow(
                title = strings.tariffLabel(TurkishTariffPeriod.T1_GUNDUZ),
                kwh = telemetry.t1Kwh,
                rateTry = tariffRates.t1TryPerKwh,
                isActive = activePeriod == TurkishTariffPeriod.T1_GUNDUZ,
                activeTag = strings.activePeriodTag,
                currency = strings.currencyUnit
            )
            TariffTierRow(
                title = strings.tariffLabel(TurkishTariffPeriod.T2_PUANT),
                kwh = telemetry.t2Kwh,
                rateTry = tariffRates.t2TryPerKwh,
                isActive = activePeriod == TurkishTariffPeriod.T2_PUANT,
                activeTag = strings.activePeriodTag,
                currency = strings.currencyUnit
            )
            TariffTierRow(
                title = strings.tariffLabel(TurkishTariffPeriod.T3_GECE),
                kwh = telemetry.t3Kwh,
                rateTry = tariffRates.t3TryPerKwh,
                isActive = activePeriod == TurkishTariffPeriod.T3_GECE,
                activeTag = strings.activePeriodTag,
                currency = strings.currencyUnit
            )
        }
    }
}

@Composable
private fun TariffTierRow(
    title: String,
    kwh: Double,
    rateTry: Double,
    isActive: Boolean,
    activeTag: String,
    currency: String
) {
    val bg = if (isActive) ElectricCyanDim else SlateElevated
    val border = if (isActive) ElectricCyan else GridStroke

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                )
                if (isActive) {
                    Text(
                        text = activeTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatNumber(kwh, 2)} kWh",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                    Text(
                        text = "${formatNumber(rateTry, 2)} $currency/kWh",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrispSilver
                    )
                }
            }
        }
    }
}

@Composable
fun SessionSubCounterCard(
    strings: AppStrings,
    sessionKwh: Double,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.5.dp, if (isPaused) IndustrialAmber else GridStrokeStrong)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.sessionCounterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.sessionCounterSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispSilver
                    )
                }
                Surface(
                    color = if (isPaused) IndustrialAmberDim else ElectricGreenDim,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isPaused) IndustrialAmber else ElectricGreen)
                ) {
                    Text(
                        text = if (isPaused) strings.sessionPaused else strings.sessionRunning,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPaused) IndustrialAmber else ElectricGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            NumericValueRow(
                value = formatNumber(sessionKwh, 3),
                unit = "kWh",
                valueColor = if (isPaused) IndustrialAmber else ElectricCyan,
                fontSizeSp = 30
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("session_pause_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPaused) ElectricGreen else IndustrialAmber,
                        contentColor = AsphaltBlack
                    )
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPaused) strings.sessionResumeBtn else strings.sessionPauseBtn,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("session_reset_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, GridStrokeStrong)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.sessionResetBtn,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                }
            }

            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = CrispSilver,
                    modifier = Modifier
                        .size(16.dp)
                        .padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.sessionComplianceNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrispSilver
                )
            }
        }
    }
}

fun formatNumber(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)
