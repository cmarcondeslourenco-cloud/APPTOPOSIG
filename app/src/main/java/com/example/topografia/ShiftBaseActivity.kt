package com.example.topografia

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ShiftBaseActivity : AppCompatActivity() {

    private var obraSelecionada: Obra? = null
    private var pontoReferencia: Point? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shift_base)
        supportActionBar?.hide()

        val spinnerObras = findViewById<Spinner>(R.id.spinnerObrasShift)
        val spinnerPontos = findViewById<Spinner>(R.id.spinnerPontosShift)
        val editN = findViewById<EditText>(R.id.editBaseNorte)
        val editE = findViewById<EditText>(R.id.editBaseEste)
        val editZ = findViewById<EditText>(R.id.editBaseAltitude)
        val editNome = findViewById<EditText>(R.id.editNovoNomeObra)
        val btnProcessar = findViewById<Button>(R.id.btnProcessarShift)
        val chkExportar = findViewById<CheckBox>(R.id.chkExportarTxt)
        val btnVoltar = findViewById<Button>(R.id.btnVoltarTela)

        // 1. Popular Spinner de Obras
        val adapterObras = ArrayAdapter(this, android.R.layout.simple_spinner_item, CadernetasActivity.listaObras.map { it.nome })
        adapterObras.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerObras.adapter = adapterObras

        spinnerObras.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                obraSelecionada = CadernetasActivity.listaObras[position]
                popularPontos(spinnerPontos, obraSelecionada!!)
                editNome.setText("${obraSelecionada!!.nome}_RECALCULADA")
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerPontos.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                pontoReferencia = obraSelecionada?.pontos?.get(position)
                pontoReferencia?.let {
                    editN.setText(it.norte.toString())
                    editE.setText(it.este.toString())
                    editZ.setText(it.elevation.toString())
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnProcessar.setOnClickListener {
            val novaN = editN.text.toString().toDoubleOrNull()
            val novaE = editE.text.toString().toDoubleOrNull()
            val novaZ = editZ.text.toString().toDoubleOrNull()
            val novoNome = editNome.text.toString().trim()

            if (novaN == null || novaE == null || novaZ == null || novoNome.isEmpty() || pontoReferencia == null) {
                Toast.makeText(this, "Preencha todos os campos para translação.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 1. CÁLCULO DO VETOR DE SHIFT (TRANSLAÇÃO GEODÉSICA)
            val deltaN = novaN - pontoReferencia!!.norte
            val deltaE = novaE - pontoReferencia!!.este
            val deltaZ = novaZ - pontoReferencia!!.elevation

            // 2. CRIA A NOVA OBRA
            val dataAtual = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val novaObra = Obra(nome = novoNome, dataCriacao = dataAtual)

            // 3. TRANSLADA TODOS OS PONTOS
            // Adiciona a nova base como o primeiro ponto (ajustada)
            val baseAjustada = Point(
                name = "${pontoReferencia!!.name}_MOD",
                norte = novaN,
                este = novaE,
                elevation = novaZ,
                code = "BASE_AJUSTADA"
            )
            novaObra.pontos.add(baseAjustada)

            // Translada os demais pontos da obra original (exceto o que serviu de referência se desejar, 
            // mas aqui transladaremos todos para manter a integridade do levantamento relativo)
            obraSelecionada?.pontos?.forEach { ponto ->
                if (ponto.id != pontoReferencia!!.id) {
                    val pRecalculado = Point(
                        id = System.currentTimeMillis() + (0..1000).random(),
                        name = ponto.name,
                        norte = ponto.norte + deltaN,
                        este = ponto.este + deltaE,
                        elevation = ponto.elevation + deltaZ,
                        code = ponto.code,
                        accuracy = "Shifted from ${pontoReferencia!!.name}"
                    )
                    novaObra.pontos.add(pRecalculado)
                }
            }

            // SALVA NO SISTEMA
            CadernetasActivity.listaObras.add(novaObra)

            // 4. VERIFICA SE DEVE EXPORTAR EM TXT (Nome;N;E;Z;D)
            if (chkExportar.isChecked) {
                exportarCadernetaPadraoTxt(novoNome, novaObra.pontos)
            }

            Toast.makeText(this, "Obra recalculada com sucesso!", Toast.LENGTH_LONG).show()
            finish()
        }

        btnVoltar.setOnClickListener { finish() }
    }

    private fun popularPontos(spinner: Spinner, obra: Obra) {
        val adapterPontos = ArrayAdapter(this, android.R.layout.simple_spinner_item, obra.pontos.map { "${it.name} (${it.code})" })
        adapterPontos.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapterPontos
    }

    private fun exportarCadernetaPadraoTxt(nomeArquivo: String, pontos: List<Point>) {
        try {
            val pastaDestino = getExternalFilesDir(null)
            val arquivoTxt = File(pastaDestino, "$nomeArquivo.txt")
            val conteudo = TxtExporter.gerarConteudoPNEZD(pontos)
            
            arquivoTxt.writeText(conteudo)
            
            Toast.makeText(this, "Arquivo exportado para Android/data/...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Erro ao exportar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
