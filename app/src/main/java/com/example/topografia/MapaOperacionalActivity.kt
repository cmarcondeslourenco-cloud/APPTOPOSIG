package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.topografia.ui.designsystem.TopoFieldTheme
import com.example.topografia.ui.map.FieldMapDataAction
import com.example.topografia.ui.map.FieldMapProjectSummary
import com.example.topografia.ui.map.FieldMapViewModel
import com.example.topografia.ui.map.TopographyMapScreen
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Mapa dedicado ao trabalho topográfico; não substitui o mapa SIG. */
class MapaOperacionalActivity : ComponentActivity() {
    private val mapViewModel: FieldMapViewModel by viewModels()
    private val importDxf = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val name = uri.lastPathSegment.orEmpty()
        if (!name.endsWith(".dxf", ignoreCase = true)) {
            Toast.makeText(this, "Selecione um arquivo DXF válido.", Toast.LENGTH_LONG).show()
        } else {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Toast.makeText(this, "DXF selecionado. A leitura e validação de coordenadas serão integradas ao importador.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val obra = SessaoSIG.projetoAtivo?.let { GerenciadorArquivosObra.carregarObra(this, it.id) ?: it }
        setContent {
            TopoFieldTheme {
                TopographyMapScreen(
                    projectName = obra?.nome,
                    projectSummary = obra?.toFieldSummary(),
                    lastBackup = BackupProjetoLocal.lastBackupLabel(this),
                    rtkStatus = ZenithBluetoothManager.getLastRTKStatus(),
                    bluetoothConnected = ZenithBluetoothManager.isConectado(),
                    viewModel = mapViewModel,
                    onDataAction = { handleDataAction(it, obra) },
                    onAssistant = {
                        startActivity(Intent(this, AssistenteOperacionalActivity::class.java)
                            .putExtra(AssistenteOperacionalActivity.EXTRA_INTENCAO, "COLETA_DADOS")
                            .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.LEVANTAMENTO_TOPOGRAFICO.name))
                    },
                    onCollect = {
                        if (obra == null) informarProjetoNecessario()
                        else startActivity(Intent(this, ColetaDadosActivity::class.java).putExtra(ColetaDadosActivity.EXTRA_OBRA_ID, obra.id))
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun handleDataAction(action: FieldMapDataAction, obra: Obra?): String = when (action) {
        FieldMapDataAction.OpenSettings -> { startActivity(Intent(this, SettingsActivity::class.java)); "Abrindo as configurações gerais do aplicativo." }
        FieldMapDataAction.ImportDxf -> if (obra == null) "Selecione uma obra antes de importar um DXF." else { importDxf.launch(arrayOf("application/dxf", "application/octet-stream", "text/*")); "Selecione o DXF para validar." }
        FieldMapDataAction.CreateLocalBackup -> if (obra == null) "Selecione uma obra antes de criar o backup." else BackupProjetoLocal.create(this, obra).fold(onSuccess = { "Backup local criado: ${it.name}" }, onFailure = { "Falha ao criar backup local: ${it.message ?: "erro desconhecido"}" })
        FieldMapDataAction.ExportDxf -> "O contrato de exportação DXF está preparado; o escritor DXF ainda não foi integrado."
        FieldMapDataAction.OpenDocuments -> "Documentos e anexos aguardam o repositório de anexos do projeto."
        FieldMapDataAction.OpenOfflineMaps -> "Mapas offline aguardam a definição do provedor cartográfico licenciado."
    }

    private fun Obra.toFieldSummary(): FieldMapProjectSummary {
        val system = configuracaoRtk.sistema
        val projectFile = File(filesDir, "projetos/${id}.json")
        val changed = if (projectFile.exists()) SimpleDateFormat("dd/MM/yyyy — HH:mm", Locale("pt", "BR")).format(Date(projectFile.lastModified())) else dataCriacao
        return FieldMapProjectSummary(nome, "UTM", system.datum.name, "${system.fusoUtm}${system.hemisferio}", "metros", pontos.size + pontosColetados.size, camadasCustomizadas.size, changed)
    }

    private fun informarProjetoNecessario() = Toast.makeText(this, "Selecione ou crie uma obra no módulo SIG antes de coletar.", Toast.LENGTH_LONG).show()
}
