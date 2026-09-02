# Fundação interna da plataforma de plugins

Data: 2026-08-29.

## Requisito confirmado

Esta entrega implementa a primeira etapa descrita em `01_CADERNO_ENGENHARIA/16_Plataforma_Plugins` e `17_Automacao_IA`, aderente a `03_ARQUITETURA/IA/Plugins/ARQUITETURA_DE_PLUGINS.md`: plugins internos compilados, catálogo explícito, permissão e confirmação antes da execução, timeout, resultado tipado e auditoria.

## Entrega

O pacote `com.example.topografia.plugins` contém contratos puros de Kotlin para:

- catálogo ordenado e validado, com o catálogo inicial somente leitura;
- autorização por permissões declaradas;
- confirmação vinculada a `callId` e ferramenta;
- resultado tipado de sucesso, bloqueio, timeout ou falha;
- auditoria obrigatória de todos os desfechos;
- executor que não aceita implementação fora do catálogo aprovado.

## Limites preservados

Não há ferramenta conectada nesta etapa. Bluetooth, NMEA, Base/Rover, persistência GNSS, mapa, importação/exportação efetiva, interface, Gradle e módulos existentes não foram alterados. O timeout é observacional/cooperativo: o executor classifica a conclusão tardia, mas não interrompe uma operação bloqueante; a futura camada de ferramenta deverá oferecer cancelamento seguro.

## Evidência de validação

Os testes unitários `PluginPlatformTest` cobrem catálogo determinístico, ferramenta desconhecida, permissão negada, confirmação ausente/vinculada e timeout com auditoria.

Comando executado em 2026-08-29:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.topografia.plugins.PluginPlatformTest --offline --console=plain --no-daemon
```

Resultado: 5 testes executados, 0 falhas, 0 erros. A evidência gerada pelo Gradle está em `app/build/test-results/testDebugUnitTest/TEST-com.example.topografia.plugins.PluginPlatformTest.xml`.
