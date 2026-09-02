# Relatório de separação — Coletora GNSS RTK

**Data:** 2026-08-28

## Mantido

- Módulo Android, Gradle wrapper e configuração de compilação.
- Coleta SIG, projetos, camadas, pontos, importação espacial e exportação TXT/SIG.
- Integração Bluetooth do receptor Zenith, dados RTK, localização e mapa.
- Testes unitários existentes para Bluetooth e exportação.

## Removido da nova cópia

- Navegação e telas de serviços urbanos: menu de módulos, SIG Web municipal, zeladoria, ideias, finanças, protocolo, mobilidade, alertas e relatórios cidadãos.
- Modelos desses serviços e seus layouts dedicados.
- Campos urbanos agregados ao modelo `Obra` e o tratamento de ocorrências urbanas no mapa.
- Registro legado de `CadernetasActivity` no manifesto: a classe não existia no código-fonte atual.
- Diretórios de build, IDE, cópias `tempo`, backups e documentos duplicados; nada disso foi apagado do projeto de origem.

## Precisa de ajustes

- Migrar o namespace `com.example.topografia` para a identidade definitiva do produto.
- Retirar a chave de Google Maps do manifesto e carregá-la por configuração local/segura.
- Revisar permissões e armazenamento para Android atual, evitando `MANAGE_EXTERNAL_STORAGE` quando possível.
- Confirmar em receptor físico o fluxo Bluetooth/NMEA/RTK e a precisão efetiva antes de uso operacional.

## Verificação

O build de depuração e os testes unitários existentes foram executados com sucesso após a separação. O APK resultante é `app/build/outputs/apk/debug/Coletora_GNSS_RTK.apk`.
