package com.example.topografia.plugins

/**
 * Contratos locais para ferramentas internas controladas. Nenhum código externo
 * é carregado: cada ferramenta é compilada e registrada explicitamente pelo app.
 */
enum class PluginPermission {
    READ_SESSION,
    READ_QUALITY,
    PREPARE_EXPORT
}

enum class ConfirmationRequirement { NEVER, OPERATOR }

data class PluginDescriptor(
    val id: String,
    val version: String,
    val displayName: String
) {
    init {
        require(id.matches(Regex("[a-z0-9-]+"))) { "Identificador de plugin inválido: $id" }
        require(version.matches(Regex("\\d+\\.\\d+\\.\\d+"))) { "Versão semântica inválida: $version" }
    }
}

data class ToolDescriptor(
    val id: String,
    val pluginId: String,
    val displayName: String,
    val permissions: Set<PluginPermission>,
    val confirmation: ConfirmationRequirement,
    val timeoutMillis: Long
) {
    init {
        require(id.matches(Regex("[a-z0-9.-]+"))) { "Identificador de ferramenta inválido: $id" }
        require(timeoutMillis > 0) { "Timeout deve ser positivo" }
    }
}

data class PluginInvocation(
    val callId: String,
    val toolId: String,
    val requestedAtMillis: Long,
    val input: Map<String, String> = emptyMap(),
    val confirmation: ConfirmationReceipt? = null
) {
    init {
        require(callId.isNotBlank()) { "callId é obrigatório" }
        require(toolId.isNotBlank()) { "toolId é obrigatório" }
    }
}

data class ConfirmationReceipt(
    val callId: String,
    val toolId: String,
    val confirmedAtMillis: Long
)

data class AuthorizationContext(val grantedPermissions: Set<PluginPermission>)

sealed interface AuthorizationDecision {
    data object Allowed : AuthorizationDecision
    data class Denied(val missingPermissions: Set<PluginPermission>) : AuthorizationDecision
}

fun interface PluginAuthorizer {
    fun authorize(required: Set<PluginPermission>, context: AuthorizationContext): AuthorizationDecision
}

object PermissionAuthorizer : PluginAuthorizer {
    override fun authorize(required: Set<PluginPermission>, context: AuthorizationContext): AuthorizationDecision {
        val missing = required - context.grantedPermissions
        return if (missing.isEmpty()) AuthorizationDecision.Allowed else AuthorizationDecision.Denied(missing)
    }
}

fun interface ConfirmationVerifier {
    fun isConfirmed(requirement: ConfirmationRequirement, invocation: PluginInvocation): Boolean
}

object BoundConfirmationVerifier : ConfirmationVerifier {
    override fun isConfirmed(requirement: ConfirmationRequirement, invocation: PluginInvocation): Boolean =
        requirement == ConfirmationRequirement.NEVER || invocation.confirmation?.let {
            it.callId == invocation.callId && it.toolId == invocation.toolId
        } == true
}

sealed interface PluginResult {
    val callId: String

    data class Success(override val callId: String, val output: Map<String, String>) : PluginResult
    data class ToolNotFound(override val callId: String, val toolId: String) : PluginResult
    data class PermissionDenied(override val callId: String, val missingPermissions: Set<PluginPermission>) : PluginResult
    data class ConfirmationRequired(override val callId: String) : PluginResult
    data class TimedOut(override val callId: String, val timeoutMillis: Long) : PluginResult
    data class Failure(override val callId: String, val reason: String) : PluginResult
}

interface PluginTool {
    val descriptor: ToolDescriptor
    fun execute(input: Map<String, String>): Map<String, String>
}

class PluginCatalog(
    plugins: List<PluginDescriptor>,
    tools: List<ToolDescriptor>
) {
    val plugins: List<PluginDescriptor> = plugins.sortedBy { it.id }
    val tools: List<ToolDescriptor> = tools.sortedBy { it.id }
    private val toolsById = this.tools.associateBy { it.id }

    init {
        require(this.plugins.map { it.id }.distinct().size == this.plugins.size) { "Plugins duplicados no catálogo" }
        require(this.tools.map { it.id }.distinct().size == this.tools.size) { "Ferramentas duplicadas no catálogo" }
        require(this.tools.all { tool -> this.plugins.any { it.id == tool.pluginId } }) {
            "Ferramenta sem plugin registrado"
        }
    }

    fun findTool(id: String): ToolDescriptor? = toolsById[id]

    companion object {
        fun initialReadOnly(): PluginCatalog = PluginCatalog(
            plugins = listOf(
                PluginDescriptor("gnss-read-plugin", "1.0.0", "Leitura GNSS"),
                PluginDescriptor("quality-plugin", "1.0.0", "Qualidade"),
                PluginDescriptor("export-preparation-plugin", "1.0.0", "Preparação de exportação")
            ),
            tools = listOf(
                ToolDescriptor("gnss.session.current", "gnss-read-plugin", "Consultar sessão", setOf(PluginPermission.READ_SESSION), ConfirmationRequirement.NEVER, 1_000),
                ToolDescriptor("quality.session.summary", "quality-plugin", "Resumir qualidade", setOf(PluginPermission.READ_QUALITY), ConfirmationRequirement.NEVER, 1_000),
                ToolDescriptor("export.plan", "export-preparation-plugin", "Planejar exportação", setOf(PluginPermission.PREPARE_EXPORT), ConfirmationRequirement.NEVER, 1_000)
            )
        )
    }
}

enum class AuditOutcome { SUCCESS, TOOL_NOT_FOUND, PERMISSION_DENIED, CONFIRMATION_REQUIRED, TIMED_OUT, FAILURE }

data class PluginAuditEvent(
    val callId: String,
    val toolId: String,
    val pluginId: String?,
    val atMillis: Long,
    val outcome: AuditOutcome,
    val detail: String
)

fun interface PluginAuditSink { fun append(event: PluginAuditEvent) }
fun interface PluginClock { fun nowMillis(): Long }

class PluginExecutor(
    private val catalog: PluginCatalog,
    registeredTools: List<PluginTool>,
    private val authorizer: PluginAuthorizer = PermissionAuthorizer,
    private val confirmationVerifier: ConfirmationVerifier = BoundConfirmationVerifier,
    private val auditSink: PluginAuditSink,
    private val clock: PluginClock
) {
    private val toolsById = registeredTools.associateBy { it.descriptor.id }

    init {
        require(registeredTools.map { it.descriptor.id }.distinct().size == registeredTools.size) { "Implementações de ferramenta duplicadas" }
        require(registeredTools.all { catalog.findTool(it.descriptor.id) == it.descriptor }) {
            "Implementação não corresponde ao catálogo aprovado"
        }
    }

    fun execute(invocation: PluginInvocation, authorization: AuthorizationContext): PluginResult {
        val descriptor = catalog.findTool(invocation.toolId)
            ?: return finish(invocation, null, AuditOutcome.TOOL_NOT_FOUND, "Ferramenta não registrada", PluginResult.ToolNotFound(invocation.callId, invocation.toolId))
        val tool = toolsById[descriptor.id]
            ?: return finish(invocation, descriptor, AuditOutcome.TOOL_NOT_FOUND, "Ferramenta sem implementação", PluginResult.ToolNotFound(invocation.callId, descriptor.id))
        val permission = authorizer.authorize(descriptor.permissions, authorization)
        if (permission is AuthorizationDecision.Denied) {
            return finish(invocation, descriptor, AuditOutcome.PERMISSION_DENIED, "Permissões ausentes: ${permission.missingPermissions.sortedBy { it.name }}", PluginResult.PermissionDenied(invocation.callId, permission.missingPermissions))
        }
        if (!confirmationVerifier.isConfirmed(descriptor.confirmation, invocation)) {
            return finish(invocation, descriptor, AuditOutcome.CONFIRMATION_REQUIRED, "Confirmação do operador ausente", PluginResult.ConfirmationRequired(invocation.callId))
        }

        val startedAt = clock.nowMillis()
        return try {
            val output = tool.execute(invocation.input)
            val elapsed = clock.nowMillis() - startedAt
            if (elapsed > descriptor.timeoutMillis) {
                finish(invocation, descriptor, AuditOutcome.TIMED_OUT, "Timeout após ${elapsed}ms", PluginResult.TimedOut(invocation.callId, descriptor.timeoutMillis))
            } else {
                finish(invocation, descriptor, AuditOutcome.SUCCESS, "Execução concluída", PluginResult.Success(invocation.callId, output.toSortedMap()))
            }
        } catch (error: Exception) {
            finish(invocation, descriptor, AuditOutcome.FAILURE, error.message ?: error.javaClass.simpleName, PluginResult.Failure(invocation.callId, error.message ?: error.javaClass.simpleName))
        }
    }

    private fun finish(invocation: PluginInvocation, descriptor: ToolDescriptor?, outcome: AuditOutcome, detail: String, result: PluginResult): PluginResult {
        auditSink.append(PluginAuditEvent(invocation.callId, invocation.toolId, descriptor?.pluginId, clock.nowMillis(), outcome, detail))
        return result
    }
}
