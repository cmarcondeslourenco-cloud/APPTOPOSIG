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

    private val importShp = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        mapViewModel.importarShp(this, uri,
            onSucesso = { Toast.makeText(this, "$it feições importadas do SHP.", Toast.LENGTH_LONG).show() },
            onErro = { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        )
    }

    private val importZip = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        mapViewModel.importarZipShp(this, uri,
            onSucesso = { Toast.makeText(this, "$it feições importadas do ZIP.", Toast.LENGTH_LONG).show() },
            onErro = { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        )
    }

    private val selecionarCodigo = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringExtra(ListaCodigosActivity.EXTRA_CODIGO_SELECIONADO)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let(mapViewModel::setCodigo)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val obraId = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        val obra = obraId.takeIf { it > 0L }?.let { GerenciadorArquivosObra.carregarObra(this, it) }
            ?: SessaoSIG.projetoAtivo?.let { GerenciadorArquivosObra.carregarObra(this, it.id) ?: it }
        
        if (obra == null) {
            informarProjetoNecessario()
            finish()
            return
        }

        mapViewModel.configurarObra(this, obra)
        intent.getStringExtra(EXTRA_CODIGO_INICIAL)?.let(mapViewModel::setCodigo)
        intent.getStringExtra(EXTRA_ALTURA_BASTAO_INICIAL)?.let(mapViewModel::setAlturaBastao)
        obra.configuracaoRtk.receptorRover?.macBluetooth?.takeIf { it.isNotBlank() }?.let { mac ->
            mapViewModel.conectarRover(mac)
        }
        
        setContent {
            TopoFieldTheme {
                com.example.topografia.ui.operacional.OperationalColetaScreen(
                    viewModel = mapViewModel,
                    onBack = { finish() },
                    onSelectCode = {
                        selecionarCodigo.launch(
                            Intent(this, ListaCodigosActivity::class.java)
                                .putExtra(ListaCodigosActivity.EXTRA_MODO_SELECAO, true)
                        )
                    },
                    onImportShp = { importShp.launch(arrayOf("application/x-qgis", "application/octet-stream")) },
                    onImportZip = { importZip.launch(arrayOf("application/zip", "application/x-zip-compressed")) }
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

    companion object {
        const val EXTRA_OBRA_ID = "obra_id"
        const val EXTRA_CODIGO_INICIAL = "codigo_inicial"
        const val EXTRA_ALTURA_BASTAO_INICIAL = "altura_bastao_inicial"
    }
}
