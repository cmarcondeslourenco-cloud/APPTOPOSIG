package com.example.topografia

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.topografia.terraplenagem.OrdemServicoTerraplenagem
import com.example.topografia.terraplenagem.StatusOrdemServico
import com.example.topografia.terraplenagem.TipoAtividadeTerraplenagem
import com.example.topografia.terraplenagem.BalancoMassasTrecho
import com.example.topografia.terraplenagem.MotorTerraplenagem
import com.example.topografia.terraplenagem.ProducaoDiariaExporter
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class OrdemServicoActivity : AppCompatActivity() {
    private lateinit var editMaquina: EditText
    private lateinit var editOperador: EditText
    private lateinit var spinnerAtividade: Spinner
    private lateinit var editEstacaInicial: EditText
    private lateinit var editEstacaFinal: EditText
    private lateinit var recyclerOs: RecyclerView
    private lateinit var txtSaldoLogistica: android.widget.TextView
    private lateinit var txtRecomendacao: android.widget.TextView
    private lateinit var adapter: OrdemServicoAdapter
    
    private var obraAtiva: Obra? = null
    private var balancoAtual: BalancoMassasTrecho? = null

    private val criarCsvLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) result.data?.data?.let(::exportarCsvReal)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ordem_servico)
        supportActionBar?.title = "Gestão de OS - Terraplenagem"

        obraAtiva = CadernetasActivity.obraAtiva

        editMaquina = findViewById(R.id.editOsMaquina)
        editOperador = findViewById(R.id.editOsOperador)
        spinnerAtividade = findViewById(R.id.spinnerOsAtividade)
        editEstacaInicial = findViewById(R.id.editOsEstacaInicial)
        editEstacaFinal = findViewById(R.id.editOsEstacaFinal)
        recyclerOs = findViewById(R.id.recyclerOs)
        txtSaldoLogistica = findViewById(R.id.txtSaldoMassaLogistica)
        txtRecomendacao = findViewById(R.id.txtRecomendacaoLogistica)

        spinnerAtividade.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, TipoAtividadeTerraplenagem.entries.map { it.name })

        configurarLista()
        atualizarPainelLogistica()

        findViewById<Button>(R.id.btnCriarOs).setOnClickListener { criarOrdemServico() }
        findViewById<Button>(R.id.btnVoltarOs).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnExportarProducao).setOnClickListener { dispararExportacaoCsv() }
    }

    private fun configurarLista() {
        val lista = obraAtiva?.ordensServico ?: mutableListOf()
        adapter = OrdemServicoAdapter(lista) { os ->
            concluirOrdemServico(os)
        }
        recyclerOs.layoutManager = LinearLayoutManager(this)
        recyclerOs.adapter = adapter
    }

    private fun criarOrdemServico() {
        val obra = obraAtiva
        if (obra == null) {
            Toast.makeText(this, "Selecione uma obra ativa primeiro.", Toast.LENGTH_LONG).show()
            return
        }
        val maquina = editMaquina.text.toString().trim()
        if (maquina.isBlank()) {
            editMaquina.error = "Informe a máquina."
            editMaquina.requestFocus()
            return
        }
        val operador = editOperador.text.toString().trim()
        if (operador.isBlank()) {
            editOperador.error = "Informe o operador."
            editOperador.requestFocus()
            return
        }
        val estacaIni = lerEstaca(editEstacaInicial, "a estaca inicial") ?: return
        val estacaFim = lerEstaca(editEstacaFinal, "a estaca final") ?: return
        if (estacaFim < estacaIni) {
            editEstacaFinal.error = "A estaca final deve ser maior ou igual à inicial."
            editEstacaFinal.requestFocus()
            return
        }

        runCatching {
            val novaOs = OrdemServicoTerraplenagem(
                id = "OS-${System.currentTimeMillis()}",
                maquina = maquina,
                operador = operador,
                atividade = TipoAtividadeTerraplenagem.entries[spinnerAtividade.selectedItemPosition],
                estacaInicial = estacaIni,
                estacaFinal = estacaFim,
                status = StatusOrdemServico.EM_EXECUCAO
            )
            
            obra.ordensServico.add(0, novaOs)
            GerenciadorDados.salvarObra(this, obra)
            adapter.notifyItemInserted(0)
            limparCampos()
            Toast.makeText(this, "Ordem de Serviço emitida para $maquina", Toast.LENGTH_SHORT).show()
        }.onFailure { Toast.makeText(this, "Não foi possível emitir a ordem de serviço: ${it.message}", Toast.LENGTH_LONG).show() }
    }

    private fun lerEstaca(campo: EditText, nome: String): Double? {
        val valor = campo.text.toString().trim().replace(',', '.').toDoubleOrNull()
        if (valor == null || !valor.isFinite()) {
            campo.error = "Informe $nome com um número válido."
            campo.requestFocus()
            return null
        }
        return valor
    }

    private fun concluirOrdemServico(os: OrdemServicoTerraplenagem) {
        val obra = obraAtiva ?: return
        val index = obra.ordensServico.indexOf(os)
        if (index != -1) {
            obra.ordensServico[index] = os.copy(status = StatusOrdemServico.CONCLUIDA)
            GerenciadorDados.salvarObra(this, obra)
            adapter.notifyItemChanged(index)
            Toast.makeText(this, "Tarefa concluída!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun limparCampos() {
        editMaquina.text.clear()
        editOperador.text.clear()
        editEstacaInicial.text.clear()
        editEstacaFinal.text.clear()
    }

    private fun atualizarPainelLogistica() {
        val obra = obraAtiva ?: return
        balancoAtual = MotorTerraplenagem.calcularBalancoLocal(obra.secoesTransversais)
        
        balancoAtual?.let { b ->
            txtSaldoLogistica.text = String.format(Locale.US, "Saldo: %.1f m³ solto", b.saldoMaterialSolto)
            txtRecomendacao.text = b.situacaoLogistica
            txtSaldoLogistica.setTextColor(if (b.saldoMaterialSolto >= 0) android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.RED)
        }
    }

    private fun dispararExportacaoCsv() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/comma-separated-values"
            putExtra(Intent.EXTRA_TITLE, "producao_diaria_${System.currentTimeMillis()}.csv")
        }
        criarCsvLauncher.launch(intent)
    }

    private fun exportarCsvReal(uri: Uri) {
        val obra = obraAtiva ?: return
        val balanco = balancoAtual ?: return
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                val csv = ProducaoDiariaExporter.gerarCsvProducao(obra, balanco)
                contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
            }.onSuccess {
                withContext(Dispatchers.Main) { Toast.makeText(this@OrdemServicoActivity, "Relatório exportado com sucesso!", Toast.LENGTH_SHORT).show() }
            }.onFailure { e ->
                withContext(Dispatchers.Main) { Toast.makeText(this@OrdemServicoActivity, "Erro na exportação: ${e.message}", Toast.LENGTH_LONG).show() }
            }
        }
    }
}
