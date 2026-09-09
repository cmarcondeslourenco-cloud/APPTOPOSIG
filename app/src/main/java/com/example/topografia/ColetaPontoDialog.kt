package com.example.topografia

import android.content.Context
import android.text.InputType
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ColetaPontoDialog {

    fun exibirDialogColeta(
        context: Context,
        pontosExistentes: List<PontoColetado>,
        coordNorteDefault: Double? = null,
        coordLesteDefault: Double? = null,
        coordAltitudeDefault: Double? = null,
        exibirCamadasSig: Boolean = true,
        onPontoSalvo: (PontoColetado) -> Unit
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_coleta_ponto, null)

        val editNumeroPonto = view.findViewById<EditText>(R.id.editNumeroPonto)
        val editNorte = view.findViewById<EditText>(R.id.editNorte)
        val editLeste = view.findViewById<EditText>(R.id.editLeste)
        val editAltitude = view.findViewById<EditText>(R.id.editAltitude)
        val spinnerCodigos = view.findViewById<Spinner>(R.id.spinnerCodigos)
        val btnNovoCodigo = view.findViewById<Button>(R.id.btnNovoCodigo)
        val conteudo = view as LinearLayout

        // --- NOVO: SELEÇÃO DE CAMADA ---
        val spinnerCamada = if (exibirCamadasSig) Spinner(context).apply {
            val listaNomes = GerenciadorCamadasSig.listaCamadas.map { it.nome }
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, listaNomes)
            val indexAtiva = GerenciadorCamadasSig.listaCamadas.indexOf(GerenciadorCamadasSig.camadaAtiva)
            if (indexAtiva >= 0) setSelection(indexAtiva)
        }.also { seletor ->
            val labelCamada = TextView(context).apply {
                text = "Camada de Destino:"
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 16, 0, 8)
            }
            conteudo.addView(labelCamada, 0)
            conteudo.addView(seletor, 1)
        } else null

        // --- NOVO: MONITORAMENTO DE QUALIDADE RTK ---
        val statusRtk = ZenithBluetoothManager.getLastRTKStatus()
        val precisaoV = statusRtk?.precisaoV
        val toleranciaV = 0.05 // Tolerância padrão de terraplenagem
        val qualidadeAdequada = statusRtk?.ehRTKFix == true && precisaoV != null && precisaoV <= toleranciaV

        val txtStatusQualidade = TextView(context).apply {
            val stText = statusRtk?.statusRtk ?: "Sem sinal"
            text = "Precisão Vertical: ${precisaoV?.let { "%.3f m".format(it) } ?: "não informada"} ($stText)"
            setTextColor(if (qualidadeAdequada)
                android.graphics.Color.parseColor("#2E7D32") else android.graphics.Color.RED)
            setPadding(0, 8, 0, 16)
            textSize = 14f
            setTypeface(null, android.graphics.Typeface.ITALIC)
        }
        conteudo.addView(txtStatusQualidade, 2)

        val checkForcarColeta = android.widget.CheckBox(context).apply {
            text = "Forçar coleta (Risco Técnico: Precisão fora do limite)"
            textSize = 12f
            visibility = if ((coordNorteDefault != null) && !qualidadeAdequada)
                android.view.View.VISIBLE else android.view.View.GONE
        }
        conteudo.addView(checkForcarColeta)

        // 1. Auto-incremento do N° do Ponto
        val proximoNumero = (pontosExistentes.maxOfOrNull { it.numeroPonto } ?: 0) + 1
        editNumeroPonto.setText(proximoNumero.toString())

        // 2. Preenchimento de Coordenadas
        coordNorteDefault?.let { editNorte.setText(String.format(Locale.US, "%.4f", it)) }
        coordLesteDefault?.let { editLeste.setText(String.format(Locale.US, "%.4f", it)) }
        coordAltitudeDefault?.let { editAltitude.setText(String.format(Locale.US, "%.3f", it)) }

        // 3. Configuração do Spinner de Códigos
        val adapterCodigos = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            GerenciadorCodigos.listaCodigos
        )
        spinnerCodigos.adapter = adapterCodigos

        // 4. Botão de Adicionar Novo Código
        btnNovoCodigo.setOnClickListener {
            exibirDialogNovoCodigo(context) {
                adapterCodigos.notifyDataSetChanged()
                spinnerCodigos.setSelection(GerenciadorCodigos.listaCodigos.size - 1)
            }
        }

        // 5. Envelopa em um ScrollView para telas pequenas
        val scrollView = android.widget.ScrollView(context)
        scrollView.addView(view)

        // 6. AlertDialog com Bloqueio de Qualidade
        val builder = AlertDialog.Builder(context)
            .setTitle(if (coordNorteDefault != null) "Coletar Ponto GNSS" else "Digitar Ponto Manual")
            .setView(scrollView)
            .setPositiveButton("Salvar", null) // Definido como null para customizar o click
            .setNegativeButton("Cancelar", null)
            
        val dialog = builder.create()
        dialog.show()

        val btnSalvar = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        
        // Bloqueio inicial
        if (coordNorteDefault != null && !qualidadeAdequada) {
            btnSalvar.isEnabled = false
            btnSalvar.alpha = 0.5f
        }

        checkForcarColeta.setOnCheckedChangeListener { _, isChecked ->
            btnSalvar.isEnabled = isChecked || qualidadeAdequada
            btnSalvar.alpha = if (btnSalvar.isEnabled) 1.0f else 0.5f
        }

        btnSalvar.setOnClickListener {
            val numPontoStr = editNumeroPonto.text.toString().trim()
            val norteStr = editNorte.text.toString().trim()
            val lesteStr = editLeste.text.toString().trim()
            val altStr = editAltitude.text.toString().trim()

            val numeroPonto = numPontoStr.toIntOrNull()
            val norte = norteStr.replace(',', '.').toDoubleOrNull()
            val este = lesteStr.replace(',', '.').toDoubleOrNull()
            val altitude = altStr.replace(',', '.').toDoubleOrNull()
            if (numeroPonto == null || norte == null || este == null || altitude == null) {
                Toast.makeText(context, "Informe P, N, E e Z com valores numéricos válidos.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            ColetaDadosValidacao.validarNumeroPonto(numeroPonto, pontosExistentes.map { it.numeroPonto })?.let {
                editNumeroPonto.error = it
                return@setOnClickListener
            }
            if (!norte.isFinite() || !este.isFinite() || !altitude.isFinite()) {
                Toast.makeText(context, "Coordenadas devem ser finitas.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (!exibirCamadasSig) {
                ColetaDadosValidacao.validarManual(CoordenadaColetaDados(norte, este, altitude))?.let { erro ->
                    Toast.makeText(context, erro, Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
            }

            val codigoSelecionado = spinnerCodigos.selectedItem?.toString() ?: "SEM_CODIGO"
            val camadaSelecionada = spinnerCamada?.selectedItem?.toString() ?: "LEVANTAMENTO_MANUAL"
            val dataHora = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())

            val novoPonto = PontoColetado(
                numeroPonto = numeroPonto,
                norte = norte,
                este = este,
                altitude = altitude,
                codigo = codigoSelecionado,
                camada = camadaSelecionada,
                dataHora = dataHora,
                origensManual = (coordNorteDefault == null)
            )

            onPontoSalvo(novoPonto)
            Toast.makeText(context, "Ponto P${novoPonto.numeroPonto} salvo com sucesso!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
    }

    private fun exibirDialogNovoCodigo(context: Context, onCodigoAdicionado: () -> Unit) {
        val input = EditText(context).apply {
            hint = "Descrição/Código (ex: MEA)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
            setPadding(40, 40, 40, 40)
        }

        AlertDialog.Builder(context)
            .setTitle("Novo Código")
            .setView(input)
            .setPositiveButton("Adicionar") { _, _ ->
                val txt = input.text.toString().trim()
                if (txt.isNotEmpty()) {
                    GerenciadorCodigos.adicionarCodigo(txt)
                    onCodigoAdicionado()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
