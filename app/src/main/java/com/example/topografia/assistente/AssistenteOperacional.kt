package com.example.topografia.assistente

import com.example.topografia.Obra
import com.example.topografia.ModuloOperacional
import com.example.topografia.ZenithBluetoothManager
import com.example.topografia.terraplenagem.MotorTerraplenagem
import com.example.topografia.terraplenagem.StatusOrdemServico
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Núcleo determinístico do Assistente Operacional.
 *
 * Ele não lê Bluetooth, arquivos ou GPS diretamente e não executa ações críticas.
 * A Activity coleta o contexto disponível e o executor da interface decide quais
 * navegações locais podem ser realizadas após a confirmação do operador.
 */
enum class IntencaoOperacional(val titulo: String) {
    COLETA_DADOS("Assistência na coleta de dados"),
    LOCACAO_PONTOS("Assistência na locação de pontos"),
    TERRAPLENAGEM("Gestão de terraplenagem e massas"),
    DRENAGEM("Conferência de drenagem e valas"),
    PAVIMENTACAO("Controle de camadas de pavimento"),
    AUDITORIA_SESSAO("Auditoria e fechamento de turno")
}

enum class AcaoAssistente(val exigeConfirmacao: Boolean) {
    ABRIR_MAPA_TOPOGRAFICO(false),
    ABRIR_MAPA_SIG(false),
    ABRIR_PROJETOS(false),
    PREPARAR_COLETA(true),
    REVISAR_DADOS(true),
    FECHAR_TURNO(true)
}

enum class DestinoFerramenta { MAPA_TOPOGRAFIA, MAPA_SIG, PROJETOS, FECHAMENTO_TURNO }

enum class PermissaoOperacional { NAVEGAR_SIG, PREPARAR_COLETA, REVISAR_DADOS }

enum class ResultadoFerramenta { SUCESSO, VALIDACAO_REPROVADA, PERMISSAO_NEGADA, CONFIRMACAO_PENDENTE }

/** Contrato estável para uma capacidade reutilizável e auditável do aplicativo. */
data class DefinicaoFerramenta(
    val acao: AcaoAssistente,
    val nome: String,
    val destino: DestinoFerramenta,
    val exigeProjetoAtivo: Boolean,
    val exigeConfirmacao: Boolean,
    val permissaoNecessaria: PermissaoOperacional,
    val suporteOffline: Boolean = true,
    val risco: String
)

data class RetornoFerramenta(
    val resultado: ResultadoFerramenta,
    val mensagem: String,
    val destino: DestinoFerramenta? = null
)

object CatalogoFerramentasOperacionais {
    private val ferramentas = listOf(
        DefinicaoFerramenta(AcaoAssistente.ABRIR_MAPA_TOPOGRAFICO, "Abrir mapa topográfico", DestinoFerramenta.MAPA_TOPOGRAFIA, false, false, PermissaoOperacional.NAVEGAR_SIG, risco = "somente navegacao"),
        DefinicaoFerramenta(AcaoAssistente.ABRIR_MAPA_SIG, "Abrir mapa SIG", DestinoFerramenta.MAPA_SIG, false, false, PermissaoOperacional.NAVEGAR_SIG, risco = "somente navegacao"),
        DefinicaoFerramenta(AcaoAssistente.ABRIR_PROJETOS, "Abrir projetos", DestinoFerramenta.PROJETOS, false, false, PermissaoOperacional.NAVEGAR_SIG, risco = "somente navegacao"),
        DefinicaoFerramenta(AcaoAssistente.PREPARAR_COLETA, "Preparar coleta", DestinoFerramenta.MAPA_TOPOGRAFIA, true, true, PermissaoOperacional.PREPARAR_COLETA, risco = "preparacao de campo"),
        DefinicaoFerramenta(AcaoAssistente.REVISAR_DADOS, "Revisar dados", DestinoFerramenta.PROJETOS, true, true, PermissaoOperacional.REVISAR_DADOS, risco = "revisao assistida"),
        DefinicaoFerramenta(AcaoAssistente.FECHAR_TURNO, "Fechar turno", DestinoFerramenta.FECHAMENTO_TURNO, true, true, PermissaoOperacional.REVISAR_DADOS, risco = "planejamento de fechamento e exportacao assistida")
    )

    fun obter(acao: AcaoAssistente): DefinicaoFerramenta = ferramentas.first { it.acao == acao }
}

object ExecutorFerramentasOperacionais {
    fun executar(acao: AcaoAssistente, contexto: ContextoOperacional, confirmada: Boolean): RetornoFerramenta {
        val ferramenta = CatalogoFerramentasOperacionais.obter(acao)
        if (ferramenta.permissaoNecessaria !in contexto.permissoesOperador) {
            return RetornoFerramenta(ResultadoFerramenta.PERMISSAO_NEGADA, "Sem permissão para ${ferramenta.nome.lowercase()}.")
        }
        if (ferramenta.exigeProjetoAtivo && !contexto.projetoAtivo) {
            return RetornoFerramenta(ResultadoFerramenta.VALIDACAO_REPROVADA, "Ative um projeto antes de ${ferramenta.nome.lowercase()}.")
        }
        if (ferramenta.exigeConfirmacao && !confirmada) {
            return RetornoFerramenta(ResultadoFerramenta.CONFIRMACAO_PENDENTE, "${ferramenta.nome} exige confirmação explícita do operador.")
        }
        return RetornoFerramenta(ResultadoFerramenta.SUCESSO, "${ferramenta.nome} autorizado.", ferramenta.destino)
    }
}

data class ContextoOperacional(
    val identificadorContexto: String,
    val geradoEmEpochMillis: Long,
    val modoOffline: Boolean,
    val permissoesOperador: Set<PermissaoOperacional>,
    val moduloAtual: ModuloOperacional = ModuloOperacional.SIG,
    val projetoAtivo: Boolean,
    val nomeProjeto: String?,
    val totalPontos: Int,
    val pontosManuais: Int,
    val pontosRtkFix: Int,
    val pontosSemStatusRtk: Int,
    val totalFeicoes: Int,
    // CONTEXTO DE TERRAPLENAGEM E QUALIDADE ATUAL
    val saldoMassaTrecho: Double? = null,
    val situacaoLogistica: String? = null,
    val totalOsAtivas: Int = 0,
    val precisaoVerticalAtual: Double? = null,
    val statusRtkAtual: String? = null,
    // NOVOS CAMPOS PARA AUTOMAÇÃO
    val ultimaEstacaBatida: Double? = null,
    val inclinacaoMaquinaAtual: Double? = null,
    /** Posição do último ponto salvo; não representa rastreamento em tempo real. */
    val ultimaPosicaoObservada: PosicaoObservada? = null,
    /** Dados técnicos só são preenchidos quando a rotina de campo os registrar. */
    val situacaoDrenagem: String? = null,
    val situacaoPavimentacao: String? = null,
    val feicoesSigGeograficas: Int = 0
) {
    companion object {
        fun de(
            obra: Obra?,
            modulo: ModuloOperacional = ModuloOperacional.SIG,
            agoraEpochMillis: Long = System.currentTimeMillis()
        ): ContextoOperacional {
            val pontos = obra?.pontos.orEmpty()
            val statusRtk = ZenithBluetoothManager.getLastRTKStatus()
            val balanco = obra?.let { MotorTerraplenagem.calcularBalancoLocal(it.secoesTransversais) }
            
            // Tenta extrair a última estaca batida dos pontos (ex: "EST-100")
            val ultimaEstaca = (
                obra?.pontos?.asReversed()?.map { "${it.name} ${it.code}" }.orEmpty() +
                    obra?.pontosColetados?.asReversed()?.map { "${it.codigo} ${it.observacao}" }.orEmpty()
                ).firstNotNullOfOrNull(::extrairEstaca)
            val ultimaCoordenada = obra?.pontosColetados?.asReversed()
                ?.firstOrNull { it.latitudeGeografica != null && it.longitudeGeografica != null }
                ?.let { PosicaoObservada(it.latitudeGeografica!!, it.longitudeGeografica!!, it.instanteMillis) }

            return ContextoOperacional(
                identificadorContexto = "obra-${obra?.id ?: "sem-projeto"}-$agoraEpochMillis",
                geradoEmEpochMillis = agoraEpochMillis,
                modoOffline = true,
                permissoesOperador = PermissaoOperacional.entries.toSet(),
                moduloAtual = modulo,
                projetoAtivo = obra != null,
                nomeProjeto = obra?.nome,
                totalPontos = pontos.size + (obra?.pontosColetados?.size ?: 0),
                pontosManuais = obra?.pontosColetados?.count { it.origensManual } ?: 0,
                pontosRtkFix = pontos.count { it.ehRTKFix },
                pontosSemStatusRtk = pontos.count { it.rtkStatus.isNullOrBlank() },
                totalFeicoes = (obra?.feicoesSig?.size ?: 0) + (obra?.entidadesSig?.size ?: 0),
                saldoMassaTrecho = balanco?.saldoMaterialSolto,
                situacaoLogistica = balanco?.situacaoLogistica,
                totalOsAtivas = obra?.ordensServico?.count { it.status == StatusOrdemServico.EM_EXECUCAO } ?: 0,
                precisaoVerticalAtual = statusRtk?.precisaoV,
                statusRtkAtual = statusRtk?.statusRtk,
                ultimaEstacaBatida = ultimaEstaca,
                ultimaPosicaoObservada = ultimaCoordenada,
                feicoesSigGeograficas = obra?.feicoesSig?.count {
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
                } ?: 0
            )
        }

        private fun extrairEstaca(texto: String): Double? = Regex(
            """\\bEST(?:ACA|AÇÃO)?[-\\s]*(\\d+(?:[.,]\\d+)?)\\b""",
            RegexOption.IGNORE_CASE
        ).find(texto)?.groupValues?.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()
    }
}

data class PosicaoObservada(
    val latitude: Double,
    val longitude: Double,
    val instanteMillis: Long?
)

data class PassoWorkflow(
    val ordem: Int,
    val descricao: String,
    val exigeConfirmacao: Boolean = false
)

data class RespostaAssistente(
    val resumo: String,
    val fatosObservados: List<String>,
    val alertas: List<String>,
    val workflow: List<PassoWorkflow>,
    val acoesDisponiveis: List<AcaoAssistente>
) {
    fun paraExibicao(): String = buildString {
        appendLine(resumo)
        appendLine()
        appendLine("CONTEXTO OBSERVADO")
        fatosObservados.forEach { appendLine("• $it") }
        if (alertas.isNotEmpty()) {
            appendLine()
            appendLine("ATENÇÃO")
            alertas.forEach { appendLine("• $it") }
        }
        appendLine()
        appendLine("WORKFLOW PROPOSTO")
        workflow.forEach { passo ->
            appendLine("${passo.ordem}. ${passo.descricao}" + if (passo.exigeConfirmacao) " (confirmação necessária)" else "")
        }
    }
}

object AssistenteOperacionalEspecializado {
    fun analisar(intencao: IntencaoOperacional, contexto: ContextoOperacional): RespostaAssistente {
        // Agora delegamos para o Gateway Inteligente que orquestra os agentes SIG
        val comando = ComandoIA(
            texto = "Solicitação ${contexto.moduloAtual.titulo}: ${intencao.titulo}",
            intencaoSugerida = intencao
        )
        
        val resultado = GatewayInteligente.validarERotear(comando, contexto)
        
        val fatos = mutableListOf<String>()
        fatos.add("Modo ativo: ${contexto.moduloAtual.titulo}")
        fatos.add("Projeto: ${contexto.nomeProjeto ?: "Desconhecido"}")
        contexto.ultimaPosicaoObservada?.let { posicao ->
            fatos.add("Última posição geográfica salva: ${"%.6f".format(posicao.latitude)}, ${"%.6f".format(posicao.longitude)}. Não é rastreamento ao vivo.")
        }
        if (contexto.precisaoVerticalAtual != null) {
             fatos.add("Qualidade: ${contexto.statusRtkAtual ?: "N/A"} (RMS V: ${"%.3f".format(contexto.precisaoVerticalAtual)}m)")
        }

        val alertas = (resultado.alertas + alertasDeQualidadeEOrigem(contexto)).distinct()
        val recomendacoes = CopilotoOperacional.recomendar(contexto)
        val workflow = resultado.workflow + CopilotoOperacional.passosIntegrados(intencao, resultado.workflow.size + 1, contexto)
        val acoes = (resultado.acoesSugeridas + if (intencao == IntencaoOperacional.AUDITORIA_SESSAO) listOf(AcaoAssistente.FECHAR_TURNO) else emptyList())
            .filter(contexto.moduloAtual::permite)
            .distinct()

        return RespostaAssistente(
            resumo = resultado.mensagem,
            fatosObservados = fatos + recomendacoes.map { it.mensagem },
            alertas = alertas,
            workflow = workflow,
            acoesDisponiveis = acoes
        )
    }

    private fun alertasDeQualidadeEOrigem(contexto: ContextoOperacional): List<String> = buildList {
        if (contexto.pontosManuais > 0) {
            add("Atenção: ${contexto.pontosManuais} pontos manuais exigem conferência antes de uso.")
        }
        if (contexto.pontosSemStatusRtk > 0) {
            add("Qualidade não pode ser inferida: ${contexto.pontosSemStatusRtk} pontos sem status RTK.")
        }
        contexto.precisaoVerticalAtual?.takeIf { it > 0.05 }?.let { precisao ->
            add("ALERTA: Precisão vertical de ${"%.3f".format(precisao)}m excede a tolerância de 5cm.")
        }
        if (contexto.ultimaPosicaoObservada == null) {
            add("Posição atual não foi observada em ponto salvo; o copiloto não infere deslocamento.")
        }
    }
}

data class EventoAuditoriaAssistente(val instante: String, val evento: String)

object AuditoriaAssistente {
    private const val PREFS = "AUDITORIA_ASSISTENTE_OPERACIONAL"
    private const val CHAVE = "eventos"
    private const val LIMITE = 50

    fun registrar(context: android.content.Context, evento: String) {
        val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        val agora = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val eventos = (prefs.getString(CHAVE, "") ?: "").lineSequence().filter { it.isNotBlank() }.toMutableList()
        eventos += "$agora|$evento"
        prefs.edit().putString(CHAVE, eventos.takeLast(LIMITE).joinToString("\n")).apply()
    }
}
