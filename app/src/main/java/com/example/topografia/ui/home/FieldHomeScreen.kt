package com.example.topografia.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Assistant
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.topografia.ZenithBluetoothManager
import com.example.topografia.ui.designsystem.FieldActionButton
import com.example.topografia.ui.designsystem.FieldModuleCard
import com.example.topografia.ui.designsystem.FieldStatusChip

private data class FieldModule(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldHomeScreen(
    projectName: String?,
    rtkStatus: ZenithBluetoothManager.RTKStatus?,
    bluetoothConnected: Boolean,
    onAssistant: () -> Unit,
    onTopography: () -> Unit,
    onSig: () -> Unit,
    onEarthworks: () -> Unit,
    onAreas: () -> Unit,
    onSettings: () -> Unit
) {
    val modules = listOf(
        FieldModule("Levantamento topográfico", "Coleta, locação e caderneta", Icons.Outlined.GpsFixed, onTopography),
        FieldModule("SIG", "Mapa, camadas e feições", Icons.Outlined.Layers, onSig),
        FieldModule("Terraplenagem", "Conferência e análise técnica", Icons.Outlined.Construction, onEarthworks),
        FieldModule("Divisão de áreas", "Geometria e coordenadas", Icons.Outlined.AccountTree, onAreas)
    )
    val solucao = rtkStatus?.statusRtk ?: "Sem leitura"
    val precisao = rtkStatus?.precisaoH?.let { "± %.3f m".format(it) } ?: "Não informada"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TOPO FIELD", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(projectName ?: "Nenhum projeto ativo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                },
                actions = {
                    androidx.compose.material3.IconButton(onClick = onSettings) {
                        androidx.compose.material3.Icon(Icons.Outlined.Settings, contentDescription = "Abrir configurações")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldStatusChip(Icons.Outlined.Bluetooth, "Bluetooth", if (bluetoothConnected) "Conectado" else "Sem receptor", Modifier.weight(1f))
                    FieldStatusChip(Icons.Outlined.GpsFixed, "GNSS", solucao, Modifier.weight(1f))
                }
            }
            item {
                Text("CENTRO OPERACIONAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                FieldActionButton(
                    text = "ASSISTENTE IA",
                    onClick = onAssistant,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(modules, key = { it.title }) { module ->
                FieldModuleCard(module.icon, module.title, module.subtitle, module.onClick)
            }
            item {
                Spacer(Modifier.padding(top = 2.dp))
                FieldStatusChip(Icons.Outlined.Straighten, "Precisão horizontal", precisao, Modifier.fillMaxWidth())
            }
        }
    }
}
