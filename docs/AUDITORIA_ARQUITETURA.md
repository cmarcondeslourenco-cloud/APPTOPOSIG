# Auditoria de arquitetura — Coletora GNSS RTK

**Escopo:** análise estática da cópia isolada em 2026-08-28. A validação em dispositivo e receptor GNSS permanece pendente.

## Validações executadas

- Referências aos módulos urbanos removidos: nenhuma remanescente no código e recursos da cópia isolada.
- Manifesto: todas as activities declaradas possuem classe correspondente.
- Duplicidade: nenhum arquivo Kotlin com conteúdo idêntico dentro da nova pasta.
- Build e testes unitários: `:app:assembleDebug :app:testDebugUnitTest` concluídos com sucesso em 2026-08-28.

## Veredito

A arquitetura é coerente como base de um aplicativo Android único de coleta, mas ainda é monolítica. A separação de produto foi concluída; a separação interna por domínios deve ser incremental para não comprometer o fluxo de campo.

## Componentes atuais

| Domínio | Componentes | Avaliação |
|---|---|---|
| GNSS/RTK | `ZenithBluetoothManager`, `DadosRtkBluetooth`, `BaseCollector` | Pertinente; validar conexão e interpretação NMEA em aparelho real. |
| SIG e mapa | `SigActivity`, `SigMapaFragment`, camadas, GeoJSON/Shapefile | Coeso, porém a tela concentra responsabilidades. |
| Coleta | `ColetaSigActivity`, `GerenciadorColetaSig`, modelos de ponto | Pertinente ao produto. |
| Projetos e dados | `Obra`, `SessaoSIG`, gerenciadores | Coerente, mas usa estado em memória e precisa de persistência explícita. |
| Exportação/importação | exportadores, `SpatialImportHelper`, `ShapefileReader` | Pertinente; exige testes com arquivos reais. |

## Código duplicado ou deslocado

- O repositório de origem possuía cópias integrais em `tempo` e `TOPOGRAFIA_PROGRAM - APP VS`, além de backups. Elas não foram levadas para este app.
- Não foram encontrados arquivos Kotlin com conteúdo idêntico dentro da cópia isolada.
- A auditoria encontrou a declaração de `CadernetasActivity` sem classe correspondente; o registro obsoleto foi removido do manifesto.
- O namespace `com.example.topografia` é legado e não representa o novo `applicationId`; foi mantido de propósito, registrado como ajuste.

## Lacunas e riscos encontrados

1. **Persistência:** `SessaoSIG` e coleções em memória podem perder dados ao encerrar o processo. Adotar Room/repositório antes de operação crítica.
2. **Chave de mapa:** a chave está no manifesto e não deve ser publicada no controle de versão.
3. **Permissões:** armazenamento amplo e permissões Bluetooth legadas precisam ser adaptados por versão de Android e justificados.
4. **Arquitetura de UI:** atividades, fragments e gerenciadores se comunicam diretamente; introduzir ViewModel e casos de uso por domínio em refatoração posterior.
5. **Confiabilidade RTK:** não há evidência estática suficiente para garantir fix, idade de correção, precisão horizontal/vertical ou integridade NTRIP.

## Conclusão

Não há referência remanescente aos módulos urbanos removidos na nova cópia. O projeto é uma base coerente para continuar; os riscos acima impedem qualificá-lo como pronto para levantamento operacional sem testes físicos e endurecimento de dados.
