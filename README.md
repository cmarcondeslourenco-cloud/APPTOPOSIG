<div align="center">

# TopSIG

### Coletora Android para topografia, GNSS/RTK e operações SIG em campo

![Android](https://img.shields.io/badge/Android-23%2B-21C77A?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20%2B%20Views-A78BFA?style=for-the-badge&logo=kotlin&logoColor=white)
![Status](https://img.shields.io/badge/status-em%20desenvolvimento-FFC400?style=for-the-badge&labelColor=0B1117)

**Precisão para decidir em campo.**

</div>

---

## Visão do produto

O **TopSIG** é uma plataforma Android *offline first* voltada a levantamentos topográficos e rotinas de engenharia civil. O aplicativo reúne coleta GNSS/RTK, mapas operacionais, cadernetas, códigos de campo e módulos técnicos em uma interface preparada para celulares e tablets usados fora do escritório.

O projeto prioriza três princípios:

- **rastreabilidade**, mantendo cada observação vinculada à obra e à sessão de campo;
- **segurança operacional**, sem substituir dados válidos quando uma gravação falha;
- **legibilidade em campo**, com alto contraste, controles diretos e estados GNSS apresentados por cor, texto e ícone.

## Capacidades do projeto

| Área | Capacidades presentes no código |
| --- | --- |
| GNSS/RTK | Bluetooth Classic SPP, interpretação NMEA, estados FIX/FLOAT e telemetria de precisão |
| Levantamento | Coleta de pontos, códigos, altura de bastão, caderneta e ponto manual |
| Mapa operacional | Google Maps, posição do rover, pontos da obra, medição, camadas e ferramentas laterais |
| SIG | Projetos, feições, camadas, importação espacial e exportação |
| Engenharia | Divisão de áreas, COGO, terraplenagem, pavimentação e drenagem |
| Operação offline | Persistência local da obra, visor offline, backup e recuperação de sessão |

> [!IMPORTANT]
> O aplicativo está em desenvolvimento e validação de campo. A presença de um módulo no código não significa que todos os seus fluxos estejam homologados para uso produtivo.

## Estado do repositório

O histórico do projeto está sendo reorganizado com cautela:

- `main`: apresentação e documentação pública do projeto;
- [`codex-web-sync`](../../tree/codex-web-sync): recuperação mais recente do código Android, registrada em 9 de setembro de 2026;
- branches de trabalho: mudanças revisadas antes de serem incorporadas à respectiva base.

As branches `main` e `codex-web-sync` possuem históricos independentes. Elas não devem ser unidas à força; a consolidação precisa preservar a versão Android validada e sua rastreabilidade.

## Arquitetura resumida

```text
GeoMax Zenith
    │ Bluetooth Classic SPP
    ▼
Sessão GNSS compartilhada
    │ NMEA + qualidade RTK
    ▼
Mapa operacional ──► coleta validada ──► obra/caderneta local
    │
    ├── códigos e atributos
    ├── ferramentas topográficas
    └── camadas SIG e visor offline
```

O aplicativo combina telas Android Views e Jetpack Compose. O mapa operacional observa uma sessão GNSS existente, evitando iniciar uma conexão concorrente com o receptor.

## Ambiente de desenvolvimento

- Android Studio com JDK compatível com o projeto
- Android SDK 34
- dispositivo ou emulador com Android 6.0 (API 23) ou superior
- chave do Google Maps configurada localmente

Na branch Android:

```bash
git switch codex-web-sync
```

Crie ou atualize `local.properties` sem versionar credenciais:

```properties
MAPS_API_KEY=sua_chave_local
```

Depois execute:

```bash
./gradlew test
./gradlew assembleDebug
```

No Windows, utilize `gradlew.bat` no lugar de `./gradlew`.

## Fluxo seguro de contribuição

1. Crie uma branch a partir da base correta (`main` para documentação ou `codex-web-sync` para o Android).
2. Evite alterações simultâneas no transporte Bluetooth, parser NMEA e interface.
3. Preserve os fluxos já validados de sessão GNSS e persistência da obra.
4. Execute os testes e gere o APK de debug antes de abrir a Pull Request.
5. Registre no PR o dispositivo testado, o cenário GNSS utilizado e o resultado observado.

## Próximos marcos

- consolidar a branch Android numa linha principal sem perder o histórico recuperado;
- concluir testes de campo com Base/Rover GeoMax Zenith;
- validar persistência contínua de pontos, códigos e ponto-base;
- fechar importação SHP/ZIP, exportação DXF e mapas offline;
- publicar APKs identificáveis e reproduzíveis.

## Autoria

Idealizado e desenvolvido por **Kleber Marcondes Lourenço**, com foco em topografia, engenharia civil e operação prática em campo.

---

<div align="center">
<sub>TopSIG • desenvolvimento orientado por testes de campo</sub>
</div>
