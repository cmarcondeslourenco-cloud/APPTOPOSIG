package com.example.topografia

import android.os.Bundle
import android.widget.Button
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class CadernetaObraActivity : AppCompatActivity() {
    private var conteudoTxtPendente: String? = null
    private val criarTxt = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val conteudo = conteudoTxtPendente
        conteudoTxtPendente = null
        if (uri == null || conteudo == null) return@registerForActivityResult
        val salvo = try {
            contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(conteudo) } != null
        } catch (_: Exception) {
            false
        }
        Toast.makeText(this, if (salvo) "Caderneta exportada em TXT P-N-E-Z-D." else "Falha ao exportar a caderneta.", Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_caderneta_obra)
        val id = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        val obra = GerenciadorArquivosObra.carregarObra(this, id) ?: SessaoSIG.projetoAtivo
        findViewById<Button>(R.id.btnFecharCadernetaObra).setOnClickListener { finish() }
        findViewById<TextView>(R.id.txtTituloCadernetaObra).text = obra?.let { "Caderneta · ${it.nome}" } ?: "Caderneta indisponível"
        preencherTabela(obra)
        findViewById<Button>(R.id.btnConverterCadernetaTxt).setOnClickListener {
            exportarCadernetaTxt(obra)
        }
    }

    private fun preencherTabela(obra: Obra?) {
        val resumo = findViewById<TextView>(R.id.txtResumoCadernetaObra)
        val tabela = findViewById<TableLayout>(R.id.tabelaCadernetaObra)
        tabela.removeAllViews()
        if (obra == null) {
            resumo.text = "Obra não encontrada."
            return
        }

        val importados = obra.pontos.count { it.origemDado == OrigemDadoCampo.LEVANTAMENTO_IMPORTADO }
        resumo.text = "$importados importados · ${obra.pontosColetados.size} coletados · P,N,E,Z,CÓDIGO"
        tabela.addView(criarLinha(listOf("P", "N (m)", "E (m)", "Z (m)", "CÓDIGO"), cabecalho = true))

        obra.pontos.forEach { ponto ->
            tabela.addView(criarLinha(listOf(
                ponto.name,
                numero(ponto.latitude),
                numero(ponto.longitude),
                numero(ponto.elevation),
                ponto.code
            )))
        }
        obra.pontosColetados.sortedBy { it.numeroPonto }.forEach { ponto ->
            tabela.addView(criarLinha(listOf(
                ponto.numeroPonto.toString(),
                numero(ponto.norte),
                numero(ponto.leste),
                numero(ponto.altitude),
                ponto.codigo
            )))
        }
        if (obra.pontos.isEmpty() && obra.pontosColetados.isEmpty()) {
            tabela.addView(criarLinha(listOf("—", "", "", "", "Sem pontos")))
        }
    }

    private fun criarLinha(valores: List<String>, cabecalho: Boolean = false): TableRow {
        val densidade = resources.displayMetrics.density
        val larguras = intArrayOf(78, 126, 126, 106, 104).map { (it * densidade).toInt() }
        val corTexto = ContextCompat.getColor(this, if (cabecalho) R.color.on_primary else R.color.text_primary)
        val linha = TableRow(this).apply {
            minimumHeight = (44 * densidade).toInt()
            if (cabecalho) setBackgroundColor(ContextCompat.getColor(this@CadernetaObraActivity, R.color.primary))
        }
        valores.forEachIndexed { indice, valor ->
            linha.addView(TextView(this).apply {
                layoutParams = TableRow.LayoutParams(larguras[indice], TableRow.LayoutParams.WRAP_CONTENT)
                minHeight = (44 * densidade).toInt()
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding((10 * densidade).toInt(), 0, (10 * densidade).toInt(), 0)
                text = valor
                textSize = if (cabecalho) 13f else 14f
                setTextColor(corTexto)
                if (cabecalho) setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
        }
        return linha
    }

    private fun numero(valor: Double): String = String.format(Locale.US, "%.3f", valor)

    private fun exportarCadernetaTxt(obra: Obra?) {
        if (obra == null) {
            Toast.makeText(this, "Nenhuma obra disponível para exportar.", Toast.LENGTH_LONG).show()
            return
        }
        val conteudo = TxtExporter.gerarConteudoPNEZD(obra.pontos) +
            TxtExporter.gerarConteudoPNEZDColetados(obra.pontosColetados)
        if (conteudo.isBlank()) {
            Toast.makeText(this, "A caderneta não possui pontos para converter.", Toast.LENGTH_LONG).show()
            return
        }
        conteudoTxtPendente = conteudo
        val nomeSeguro = obra.nome.replace(Regex("[^A-Za-z0-9_-]"), "_")
        criarTxt.launch("${nomeSeguro}_CADERNETA_PNEZD.txt")
    }

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_CADERNETA"
    }
}
