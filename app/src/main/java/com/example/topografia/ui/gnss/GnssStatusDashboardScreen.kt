package com.example.topografia.ui.gnss

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.topografia.R
import com.example.topografia.ui.designsystem.FieldMetricCard
import com.example.topografia.ui.designsystem.TopoFieldTheme
import java.util.Locale

enum class RtkSolutionType { FIXED, FLOAT, AUTONOMOUS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GnssStatusDashboardScreen(
    modifier: Modifier = Modifier,
    solutionType: RtkSolutionType = RtkSolutionType.FIXED,
    satCount: Int = 18,
    roverBattery: Int = 85,
    baseBattery: Int = 92,
    hrzPrecision: Double = 0.012,
    vrtPrecision: Double = 0.024,
    pdop: Double = 1.2,
    ageOfDiff: Double = 1.0,
    uhfChannel: Int = 1,
    uhfFreq: Double = 461.050,
    uhfSignal: Int = 4,
    lastUpdate: String = "11:05:22",
    deviceName: String = "Zenith35_RTK",
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.status_sistema), fontWeight = FontWeight.Bold) },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF4DA8FF))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = deviceName,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(end = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Last update banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Última atualização: $lastUpdate",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Main Solution Card
            SolutionStatusCard(solutionType)

            // Primary Metrics Rows
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusDashboardItem(
                    icon = Icons.Default.SettingsInputAntenna,
                    label = stringResource(R.string.satelites),
                    value = "$satCount",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatusDashboardItem(
                    icon = Icons.Default.Radio,
                    label = stringResource(R.string.radio_uhf),
                    value = "Ch $uhfChannel / ${uhfFreq}MHz",
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusDashboardItem(
                    icon = Icons.Default.QueryStats,
                    label = "PDOP",
                    value = String.format(Locale.US, "%.2f", pdop),
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                StatusDashboardItem(
                    icon = Icons.Default.Link,
                    label = stringResource(R.string.link_dados),
                    value = "UHF / RTK",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Accuracy Metrics
            Text(
                text = "Qualidade e Precisão",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FieldMetricCard(
                    icon = Icons.Default.GpsFixed,
                    label = stringResource(R.string.precisao_h),
                    value = "${String.format(Locale.US, "%.3f", hrzPrecision)}m",
                    modifier = Modifier.weight(1f)
                )
                FieldMetricCard(
                    icon = Icons.Default.Height,
                    label = stringResource(R.string.precisao_v),
                    value = "${String.format(Locale.US, "%.3f", vrtPrecision)}m",
                    modifier = Modifier.weight(1f)
                )
            }

            // Battery and System Status
            Text(
                text = "Energia e Link",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BatteryStatusRow(
                    label = stringResource(R.string.bateria_rover),
                    percentage = roverBattery,
                    icon = Icons.Default.Smartphone
                )
                BatteryStatusRow(
                    label = stringResource(R.string.bateria_base),
                    percentage = baseBattery,
                    icon = Icons.Default.Router
                )
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.idade_corr), style = MaterialTheme.typography.bodyMedium)
                    Text("${ageOfDiff}s", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = if (ageOfDiff > 2.0) Color.Yellow else Color.Unspecified)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.sinal_uhf), style = MaterialTheme.typography.bodyMedium)
                    Text("Signal: $uhfSignal/5", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { /* Refresh logic */ },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Atualizar Dados")
            }
        }
    }
}

@Composable
fun SolutionStatusCard(solutionType: RtkSolutionType) {
    val (backgroundColor, textColor, label) = when (solutionType) {
        RtkSolutionType.FIXED -> Triple(Color(0xFF388E3C), Color.White, stringResource(R.string.status_fixo))
        RtkSolutionType.FLOAT -> Triple(Color(0xFFFBC02D), Color.Black, stringResource(R.string.status_float))
        RtkSolutionType.AUTONOMOUS -> Triple(Color(0xFFD32F2F), Color.White, stringResource(R.string.status_autonomo))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.solucao_rtk),
                style = MaterialTheme.typography.labelLarge,
                color = textColor.copy(alpha = 0.8f)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Black,
                color = textColor
            )
        }
    }
}

@Composable
fun StatusDashboardItem(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BatteryStatusRow(
    label: String,
    percentage: Int,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(8.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percentage / 100f)
                        .fillMaxHeight()
                        .background(
                            when {
                                percentage > 20 -> Color(0xFF388E3C)
                                else -> Color(0xFFD32F2F)
                            },
                            RoundedCornerShape(4.dp)
                        )
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text("$percentage%", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GnssStatusDashboardScreenPreview() {
    TopoFieldTheme {
        GnssStatusDashboardScreen()
    }
}
