package com.example.topografia

/**
 * Interface de abstração sobre preferências persistidas.
 * Permite teste unitário em JVM puro sem dependência Android.
 * RF-023 — Recuperação de Sessão Órfã.
 */
interface SessaoPrefs {
    fun salvar(chave: String, valor: String)
    fun salvar(chave: String, valor: Long)
    fun lerString(chave: String): String?
    fun lerLong(chave: String, padrao: Long = -1L): Long
    fun remover(vararg chaves: String)
}

/**
 * Estado de sessão salvo em armazenamento local.
 * Todos os campos são primitivos serializáveis para SharedPreferences.
 */
data class EstadoSessaoSalvo(
    val obraId: Long,
    val macRover: String?,
    val ultimoCodigo: String,
    val ultimaAltura: String,
    val instanteMillis: Long
)

/**
 * Gerencia o salvamento e a recuperação de sessões órfãs de coleta.
 *
 * Regras:
 * - Sessão com mais de [TIMEOUT_MILLIS] é descartada silenciosamente (R1).
 * - Se obraId não pode ser verificado, o chamador deve descartar (R2).
 * - Não conecta Bluetooth, não lê GNSS, não altera dados de obra (R3).
 * - Retomada sempre explícita — sem retomada silenciosa (R4).
 * - Sessão com leitura pausada pelo operador NÃO deve ser salva (R5, responsabilidade do chamador).
 */
object SessionRecoveryManager {

    /** Timeout de campo: sessão com mais de 4 horas é descartada. */
    const val TIMEOUT_MILLIS: Long = 4 * 60 * 60 * 1_000L // 4h

    private const val KEY_OBRA_ID    = "sr_obra_id"
    private const val KEY_MAC_ROVER  = "sr_mac_rover"
    private const val KEY_CODIGO     = "sr_ultimo_codigo"
    private const val KEY_ALTURA     = "sr_ultima_altura"
    private const val KEY_INSTANTE   = "sr_instante_millis"
    private const val SEM_MAC        = "__NENHUM__"

    /**
     * Persiste o estado atual da sessão de coleta.
     * Deve ser chamado em [ColetaDadosActivity.onPause] somente quando a leitura não está pausada voluntariamente.
     */
    fun salvarEstadoSessao(
        prefs: SessaoPrefs,
        obraId: Long,
        macRover: String?,
        ultimoCodigo: String,
        ultimaAltura: String,
        agoraMillis: Long = System.currentTimeMillis()
    ) {
        prefs.salvar(KEY_OBRA_ID, obraId)
        prefs.salvar(KEY_MAC_ROVER, macRover ?: SEM_MAC)
        prefs.salvar(KEY_CODIGO, ultimoCodigo)
        prefs.salvar(KEY_ALTURA, ultimaAltura)
        prefs.salvar(KEY_INSTANTE, agoraMillis)
    }

    /**
     * Recupera sessão salva se válida.
     * Retorna null se: não há sessão · sessão expirada · obraId ausente.
     * O chamador é responsável por verificar se obraId corresponde a obra existente (R2).
     */
    fun recuperarEstadoSessao(
        prefs: SessaoPrefs,
        agoraMillis: Long = System.currentTimeMillis()
    ): EstadoSessaoSalvo? {
        val obraId = prefs.lerLong(KEY_OBRA_ID)
        if (obraId == -1L) return null // nenhuma sessão salva

        val instante = prefs.lerLong(KEY_INSTANTE)
        if (instante == -1L) return null // estado corrompido

        val decorrido = agoraMillis - instante
        if (decorrido < 0L || decorrido >= TIMEOUT_MILLIS) {
            limparSessao(prefs) // descarte silencioso (R1)
            return null
        }

        val macRaw = prefs.lerString(KEY_MAC_ROVER)
        return EstadoSessaoSalvo(
            obraId       = obraId,
            macRover     = if (macRaw == SEM_MAC || macRaw == null) null else macRaw,
            ultimoCodigo = prefs.lerString(KEY_CODIGO).orEmpty(),
            ultimaAltura = prefs.lerString(KEY_ALTURA).orEmpty(),
            instanteMillis = instante
        )
    }

    /**
     * Remove todos os dados da sessão salva.
     * Deve ser chamado após salvar ponto com sucesso ou ao encerrar normalmente.
     */
    fun limparSessao(prefs: SessaoPrefs) {
        prefs.remover(KEY_OBRA_ID, KEY_MAC_ROVER, KEY_CODIGO, KEY_ALTURA, KEY_INSTANTE)
    }
}
