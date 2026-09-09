# ADR-001: Isolar a Coletora GNSS RTK do aplicativo de serviços urbanos

**Status:** Aceito  
**Data:** 2026-08-28  
**Decisor:** Equipe TOPGEOPRO

## Contexto

O projeto `TOPOGRAFIA_PROGRAM` combinava funções de coleta GNSS/SIG com telas e modelos de serviços urbanos. Essa união confunde o produto, aumenta o tamanho do APK e introduz dependências de domínio que não pertencem ao trabalho de campo.

## Decisão

Criar `COLETORA_GNSS_RTK` como projeto Android independente, mantendo o módulo `app`, Bluetooth, localização, SIG, camadas, coleta e exportação. Os componentes urbanos não fazem parte da nova pasta. O projeto de origem não é alterado.

## Opções consideradas

| Opção | Avaliação |
|---|---|
| Manter tudo no mesmo projeto | Menor esforço imediato, mas mantém acoplamento entre produtos. |
| Criar novo app e preservar o núcleo RTK | Escolhida: reduz risco e preserva o código validável existente. |
| Reescrever do zero | Maior risco; descarta lógica de campo já implementada. |

## Consequências

- O APK passa a ter identidade e pacote de instalação próprios.
- Não há compartilhamento acidental de navegação, modelos ou permissões com o produto urbano.
- O namespace Kotlin legado foi preservado temporariamente para não criar uma refatoração ampla sem testes instrumentados.

## Próximas ações

1. Migrar gradualmente para pacotes por domínio: `gnss`, `sig`, `projetos`, `exportacao` e `ui`.
2. Substituir estado global em `SessaoSIG` e coleções de atividade por repositórios persistentes.
3. Proteger a chave de Maps e rever a estratégia de armazenamento externo antes de distribuição.
