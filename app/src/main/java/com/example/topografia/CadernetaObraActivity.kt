package com.example.topografia

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class CadernetaObraActivity : AppCompatActivity() {
    private var obra: Obra? = null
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

    private val importarTxt = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }?.let { conteudo ->
                val novos = TxtImporter.importarPnezd(conteudo)
                if (novos.isNotEmpty()) {
                    obra?.let { o ->
                        val numeros = o.pontosColetados.map { it.numeroPonto }.toMutableSet()
                        val erro = novos.firstNotNullOfOrNull { ponto ->
                            ColetaDadosValidacao.validarNumeroPonto(ponto.numeroPonto, numeros)
                                ?: ColetaDadosValidacao.validarManual(CoordenadaColetaDados(ponto.norte, ponto.este, ponto.altitude))
                                .also { if (it == null) numeros.add(ponto.numeroPonto) }
                        }
                        if (erro != null) throw IllegalArgumentException(erro)
                        o.pontosColetados.addAll(novos)
                        if (!GerenciadorArquivosObra.salvarObra(this, o)) {
                            o.pontosColetados.removeAll(novos.toSet())
                            throw IllegalStateException("Falha ao salvar a obra.")
                        }
                        SessaoSIG.projetoAtivo = o
                        preencherTabela(o)
                        Toast.makeText(this, "${novos.size} pontos importados.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Erro na importação: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_caderneta_obra)
        val id = intent.getLongExtra(EXTRA_OBRA_ID, SessaoSIG.projetoAtivo?.id ?: -1L)
        
        // Prioridade ao carregamento do arquivo completo. 
        // Se falhar e houver projeto ativo compatível, usa o ativo (que já deve ser completo).
        obra = GerenciadorArquivosObra.carregarObra(this, id) 
            ?: SessaoSIG.projetoAtivo?.takeIf { it.id == id }
            
        if (obra == null) {
            Toast.makeText(this, "Aviso: Dados completos da obra não carregados.", Toast.LENGTH_LONG).show()
        }

        findViewById<Button>(R.id.btnFecharCadernetaObra).setOnClickListener { finish() }
        findViewById<TextView>(R.id.txtTituloCadernetaObra).text = obra?.let { "Caderneta · ${it.nome}" } ?: "Caderneta indisponível"
        preencherTabela(obra)
        findViewById<Button>(R.id.btnConverterCadernetaTxt).setOnClickListener {
            exportarCadernetaTxt(obra)
        }
        findViewById<Button>(R.id.btnImportarTxt).setOnClickListener {
            importarTxt.launch("text/plain")
        }
        findViewById<Button>(R.id.btnAbrirCodigos).setOnClickListener {
            startActivity(Intent(this, ListaCodigosActivity::class.java))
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
                numero(ponto.norte),
                numero(ponto.este),
                numero(ponto.elevation),
                ponto.code
            )))
        }
        obra.pontosColetados.sortedBy { it.numeroPonto }.forEach { ponto ->
            tabela.addView(criarLinha(listOf(
                ponto.numeroPonto.toString(),
                numero(ponto.norte),
                numero(ponto.este),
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
        val larguras = intArrayOf(70, 110, 110, 110, 110).map { (it * densidade).toInt() }
        val corTexto = ContextCompat.getColor(this, if (cabecalho) R.color.on_primary else R.color.text_primary)
        val linha = TableRow(this).apply {
            minimumHeight = (48 * densidade).toInt()
            if (cabecalho) setBackgroundColor(ContextCompat.getColor(this@CadernetaObraActivity, R.color.primary))
        }
        valores.forEachIndexed { indice, valor ->
            linha.addView(TextView(this).apply {
                layoutParams = TableRow.LayoutParams(larguras[indice], TableRow.LayoutParams.WRAP_CONTENT)
                minHeight = (48 * densidade).toInt()
                gravity = android.view.Gravity.CENTER
                setPadding((8 * densidade).toInt(), (8 * densidade).toInt(), (8 * densidade).toInt(), (8 * densidade).toInt())
                text = valor
                textSize = if (cabecalho) 12f else 13f
                setTextColor(corTexto)
                if (cabecalho) setTypeface(typeface, android.graphics.Typeface.BOLD)
                else setBackgroundResource(if (indice % 2 == 0) android.R.color.transparent else R.color.surface_variant)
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
