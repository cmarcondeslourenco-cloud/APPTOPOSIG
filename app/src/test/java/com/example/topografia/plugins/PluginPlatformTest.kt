package com.example.topografia.plugins

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PluginPlatformTest {
    @Test
    fun `catalogo inicial e deterministico e somente leitura`() {
        val catalog = PluginCatalog.initialReadOnly()

        assertEquals(listOf("export-preparation-plugin", "gnss-read-plugin", "quality-plugin"), catalog.plugins.map { it.id })
        assertEquals(listOf("export.plan", "gnss.session.current", "quality.session.summary"), catalog.tools.map { it.id })
        assertTrue(catalog.tools.all { it.confirmation == ConfirmationRequirement.NEVER })
    }

    @Test
    fun `executor bloqueia ferramenta desconhecida e audita sem executar`() {
        val fixture = fixture()

        val result = fixture.executor.execute(PluginInvocation("c-1", "unknown.tool", 0), allowAll)

        assertIs<PluginResult.ToolNotFound>(result)
        assertEquals(0, fixture.executions)
        assertEquals(AuditOutcome.TOOL_NOT_FOUND, fixture.events.single().outcome)
    }

    @Test
    fun `executor bloqueia permissao antes da ferramenta`() {
        val fixture = fixture()

        val result = fixture.executor.execute(PluginInvocation("c-2", tool.id, 0), AuthorizationContext(emptySet()))

        assertIs<PluginResult.PermissionDenied>(result)
        assertEquals(0, fixture.executions)
        assertEquals(AuditOutcome.PERMISSION_DENIED, fixture.events.single().outcome)
    }

    @Test
    fun `executor exige confirmacao vinculada a chamada`() {
        val fixture = fixture(confirmation = ConfirmationRequirement.OPERATOR)

        val missing = fixture.executor.execute(PluginInvocation("c-3", tool.id, 0), allowAll)
        val mismatched = fixture.executor.execute(PluginInvocation("c-4", tool.id, 0, confirmation = ConfirmationReceipt("other", tool.id, 0)), allowAll)
        val confirmed = fixture.executor.execute(PluginInvocation("c-5", tool.id, 0, confirmation = ConfirmationReceipt("c-5", tool.id, 0)), allowAll)

        assertIs<PluginResult.ConfirmationRequired>(missing)
        assertIs<PluginResult.ConfirmationRequired>(mismatched)
        assertEquals(mapOf("status" to "ok"), assertIs<PluginResult.Success>(confirmed).output)
        assertEquals(1, fixture.executions)
        assertEquals(listOf(AuditOutcome.CONFIRMATION_REQUIRED, AuditOutcome.CONFIRMATION_REQUIRED, AuditOutcome.SUCCESS), fixture.events.map { it.outcome })
    }

    @Test
    fun `executor retorna timeout e registra auditoria`() {
        val clock = MutableClock(0, 15)
        val fixture = fixture(timeoutMillis = 10, clock = clock)

        val result = fixture.executor.execute(PluginInvocation("c-6", tool.id, 0), allowAll)

        assertIs<PluginResult.TimedOut>(result)
        assertEquals(AuditOutcome.TIMED_OUT, fixture.events.single().outcome)
    }

    private fun fixture(
        confirmation: ConfirmationRequirement = ConfirmationRequirement.NEVER,
        timeoutMillis: Long = 1_000,
        clock: PluginClock = MutableClock(0, 0)
    ): Fixture {
        val descriptor = tool.copy(confirmation = confirmation, timeoutMillis = timeoutMillis)
        val catalog = PluginCatalog(listOf(plugin), listOf(descriptor))
        val events = mutableListOf<PluginAuditEvent>()
        var executions = 0
        val implementation = object : PluginTool {
            override val descriptor = descriptor
            override fun execute(input: Map<String, String>): Map<String, String> {
                executions += 1
                return mapOf("status" to "ok")
            }
        }
        val executor = PluginExecutor(catalog, listOf(implementation), auditSink = PluginAuditSink { events += it }, clock = clock)
        return Fixture(executor, events) { executions }
    }

    private data class Fixture(val executor: PluginExecutor, val events: List<PluginAuditEvent>, val executionCount: () -> Int) {
        val executions: Int get() = executionCount()
    }

    private class MutableClock(private vararg val values: Long) : PluginClock {
        private var index = 0
        override fun nowMillis(): Long {
            require(values.isNotEmpty()) { "MutableClock requer ao menos um instante." }
            return values[(index++).coerceAtMost(values.lastIndex)]
        }
    }

    private companion object {
        val plugin = PluginDescriptor("test-plugin", "1.0.0", "Teste")
        val tool = ToolDescriptor("test.read", plugin.id, "Ler", setOf(PluginPermission.READ_SESSION), ConfirmationRequirement.NEVER, 1_000)
        val allowAll = AuthorizationContext(PluginPermission.entries.toSet())
    }
}
