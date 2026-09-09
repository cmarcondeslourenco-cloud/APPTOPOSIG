package com.example.topografia

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Testes unitários para [SessionRecoveryManager] — RF-023.
 * Usa [MapSessaoPrefs] (JVM puro) sem dependência Android.
 */
class SessionRecoveryManagerTest {

    /** Implementação de teste de [SessaoPrefs] usando mapa em memória. */
    private class MapSessaoPrefs : SessaoPrefs {
        val dados = mutableMapOf<String, String>()
        override fun salvar(chave: String, valor: String) { dados[chave] = valor }
        override fun salvar(chave: String, valor: Long)   { dados[chave] = valor.toString() }
        override fun lerString(chave: String): String?    = dados[chave]
        override fun lerLong(chave: String, padrao: Long): Long =
            dados[chave]?.toLongOrNull() ?: padrao
        override fun remover(vararg chaves: String) { chaves.forEach { dados.remove(it) } }
    }

    private lateinit var prefs: MapSessaoPrefs
    private val AGORA = 1_000_000_000L // instante fixo de referência

    @Before
    fun setup() {
        prefs = MapSessaoPrefs()
    }

    // ─── CA1 · salvar e recuperar dentro do timeout ─────────────────────────
    @Test
    fun `salvarERecuperar_retornaEstadoSalvo`() {
        SessionRecoveryManager.salvarEstadoSessao(
            prefs        = prefs,
            obraId       = 42L,
            macRover     = "AA:BB:CC:DD:EE:FF",
            ultimoCodigo = "ESTACA",
            ultimaAltura = "1.75",
            agoraMillis  = AGORA
        )
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = AGORA + 60_000L)
        assertNotNull(estado)
        assertEquals(42L, estado!!.obraId)
        assertEquals("AA:BB:CC:DD:EE:FF", estado.macRover)
        assertEquals("ESTACA", estado.ultimoCodigo)
        assertEquals("1.75", estado.ultimaAltura)
    }

    // ─── CA3 · sessão expirada (> 4h) ───────────────────────────────────────
    @Test
    fun `sessaoExpirada_retornaNull`() {
        SessionRecoveryManager.salvarEstadoSessao(
            prefs        = prefs,
            obraId       = 1L,
            macRover     = null,
            ultimoCodigo = "MARCO",
            ultimaAltura = "2.0",
            agoraMillis  = AGORA
        )
        val expirado = AGORA + SessionRecoveryManager.TIMEOUT_MILLIS + 1L
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = expirado)
        assertNull("Sessão expirada deve retornar null", estado)
    }

    // ─── CA6 · limpar sessão após salvar ponto ───────────────────────────────
    @Test
    fun `limparSessao_recuperacaoRetornaNull`() {
        SessionRecoveryManager.salvarEstadoSessao(
            prefs        = prefs,
            obraId       = 5L,
            macRover     = "11:22:33:44:55:66",
            ultimoCodigo = "PV",
            ultimaAltura = "1.5",
            agoraMillis  = AGORA
        )
        SessionRecoveryManager.limparSessao(prefs)
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = AGORA + 1_000L)
        assertNull("Após limpar, recuperação deve retornar null", estado)
    }

    // ─── sem sessão inicial ──────────────────────────────────────────────────
    @Test
    fun `semSessaoSalva_retornaNull`() {
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = AGORA)
        assertNull("Sem sessão salva, deve retornar null", estado)
    }

    // ─── macRover null é preservado ─────────────────────────────────────────
    @Test
    fun `macRoverNulo_preservadoCorretamente`() {
        SessionRecoveryManager.salvarEstadoSessao(
            prefs        = prefs,
            obraId       = 7L,
            macRover     = null,
            ultimoCodigo = "BASE",
            ultimaAltura = "",
            agoraMillis  = AGORA
        )
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = AGORA + 100L)
        assertNotNull(estado)
        assertNull("macRover deve ser null quando não informado", estado!!.macRover)
    }

    // ─── timeout exato no limite ainda expirado ──────────────────────────────
    @Test
    fun `sessaoExatamenteNoTimeout_retornaNull`() {
        SessionRecoveryManager.salvarEstadoSessao(
            prefs        = prefs,
            obraId       = 9L,
            macRover     = null,
            ultimoCodigo = "",
            ultimaAltura = "",
            agoraMillis  = AGORA
        )
        val noLimite = AGORA + SessionRecoveryManager.TIMEOUT_MILLIS
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = noLimite)
        assertNull("Exatamente no limite do timeout deve expirar", estado)
    }

    // ─── segundo salvar sobrescreve o primeiro ───────────────────────────────
    @Test
    fun `segundoSalvar_sobrescreve`() {
        SessionRecoveryManager.salvarEstadoSessao(prefs, 1L, "AA", "COD1", "1.0", AGORA)
        SessionRecoveryManager.salvarEstadoSessao(prefs, 2L, "BB", "COD2", "2.0", AGORA + 10L)
        val estado = SessionRecoveryManager.recuperarEstadoSessao(prefs, agoraMillis = AGORA + 20L)
        assertNotNull(estado)
        assertEquals(2L, estado!!.obraId)
        assertEquals("BB", estado.macRover)
        assertEquals("COD2", estado.ultimoCodigo)
    }
}
