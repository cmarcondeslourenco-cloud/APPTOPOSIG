package com.example.topografia

import android.app.AlertDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class RedeGeodesicaActivity : AppCompatActivity() {
    private lateinit var obra: Obra
    private lateinit var pastas: Spinner
    private lateinit var bases: Spinner
    private lateinit var basesGlobais: Spinner
    private lateinit var nomePasta: EditText
    private lateinit var dados: DadosRedeGeodesica
    private var basesDaObra: List<BaseObraRtk> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rede_geodesica)
        val id = intent.getLongExtra(EXTRA_OBRA_ID, -1L)
        obra = GerenciadorArquivosObra.carregarObra(this, id)
            ?: return finish()
        pastas = findViewById(R.id.spPastaRede)
        bases = findViewById(R.id.spBaseRede)
        basesGlobais = findViewById(R.id.spBaseGlobalRede)
        nomePasta = findViewById(R.id.edtNomePastaRede)
        dados = RepositorioRedeGeodesica.carregar(this)
        atualizarPastas()
        atualizarBases()
        atualizarBasesGlobais()
        findViewById<Button>(R.id.btnCriarPastaRede).setOnClickListener { criarPasta() }
        findViewById<Button>(R.id.btnAdicionarBaseRede).setOnClickListener { adicionarBase() }
        findViewById<Button>(R.id.btnUsarBaseGlobal).setOnClickListener { usarBaseGlobal() }
        findViewById<Button>(R.id.btnFecharRede).setOnClickListener { finish() }
    }

    private fun atualizarBasesGlobais() {
        val itens = dados.bases.map {
            "${it.base.nomePonto} · ${it.base.codigo} · ${it.obraOrigemNome}"
        }
        basesGlobais.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Selecione uma Base da Rede Geodésica") + itens
        )
    }

    private fun atualizarPastas() {
        val itens = dados.pastas.map { pasta ->
            val prefixo = if (pasta.paiId == null || pasta.paiId == "raiz") "" else "↳ "
            "$prefixo${pasta.nome}"
        }
        pastas.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, itens)
    }

    private fun atualizarBases() {
        basesDaObra = obra.configuracaoRtk.bases.ifEmpty {
            obra.configuracaoRtk.base?.let(::listOf).orEmpty()
        }
        bases.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Selecione uma Base da obra") +
                basesDaObra.map { "${it.nomePonto} · ${it.codigo}" }
        )
    }

    private fun criarPasta() {
        val nome = nomePasta.text.toString().trim()
        if (nome.isBlank()) return mensagem("Informe o nome da pasta.")
        val pai = dados.pastas.getOrNull(pastas.selectedItemPosition)?.id ?: "raiz"
        dados.pastas += PastaRedeGeodesica(
            id = "pasta-${System.currentTimeMillis()}",
            nome = nome,
            paiId = pai
        )
        if (!RepositorioRedeGeodesica.salvar(this, dados)) return mensagem("Falha ao salvar a pasta.")
        nomePasta.text.clear()
        atualizarPastas()
        mensagem("Pasta criada.")
    }

    private fun adicionarBase() {
        val base = basesDaObra.getOrNull(bases.selectedItemPosition - 1)
            ?: return mensagem("Selecione uma Base da obra.")
        val pasta = dados.pastas.getOrNull(pastas.selectedItemPosition) ?: return mensagem("Selecione uma pasta.")
        if (!RepositorioRedeGeodesica.adicionarBase(this, base, obra, pasta.id)) {
            return mensagem("Falha ao adicionar a Base à rede geodésica.")
        }
        mensagem("Base ${base.nomePonto} adicionada à Rede Geodésica.")
        atualizarBasesGlobais()
    }

    private fun usarBaseGlobal() {
        val referencia = dados.bases.getOrNull(basesGlobais.selectedItemPosition - 1)
            ?: return mensagem("Selecione uma Base da Rede Geodésica.")
        val config = obra.configuracaoRtk
        val atualizadas = RedeBasesGeodesicas.incluirOuAtualizar(
            RedeBasesGeodesicas.listar(config),
            referencia.base
        )
        obra.configuracaoRtk = config.copy(bases = atualizadas)
        RegistroBaseCaderneta.criarSeAusente(
            obra,
            referencia.base,
            "Rede Geodésica · ${referencia.obraOrigemNome}"
        )?.let(obra.pontosColetados::add)
        if (!GerenciadorArquivosObra.salvarObra(this, obra)) {
            return mensagem("Falha ao copiar a Base para a obra.")
        }
        mensagem("Base ${referencia.base.nomePonto} copiada para a obra atual.")
    }

    private fun mensagem(texto: String) =
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show()

    companion object {
        const val EXTRA_OBRA_ID = "OBRA_ID_REDE_GEODESICA"
    }
}
