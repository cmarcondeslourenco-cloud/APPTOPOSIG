# Coletora GNSS RTK

Aplicativo Android isolado para coleta topográfica, recepção GNSS via Bluetooth, gestão de projetos SIG, camadas, pontos e exportações.

O projeto anterior foi preservado integralmente em `../TOPOGRAFIA_PROGRAM`. Esta pasta contém somente a vertente de coleta, sem os módulos de serviços urbanos.

## Execução

1. Crie `local.properties` com o caminho do Android SDK (`sdk.dir=...`).
2. Execute `gradlew.bat :app:assembleDebug --console=plain --no-daemon`.
3. O APK será gerado em `app/build/outputs/apk/debug/Coletora_GNSS_RTK.apk`.

## Estado da arquitetura

O código continua organizado como um único módulo Android por motivos de estabilidade. A evolução recomendada está documentada em `docs/ADR-001-arquitetura-coletora.md` e a auditoria em `docs/AUDITORIA_ARQUITETURA.md`.
