# Refinamento Completo da Interface - App Topografia

Este plano descreve a modernização visual e de usabilidade do aplicativo, transformando-o em uma ferramenta técnica de campo profissional, com foco em legibilidade, hierarquia e robustez.

## User Review Required

> [!IMPORTANT]
> A transição para um design mais "flat" e técnico removerá os efeitos metálicos e 3D atuais. A identidade visual será baseada em cores sólidas, gradientes sutis e hierarquia tipográfica clara.

> [!NOTE]
> As funcionalidades existentes (GNSS, Bluetooth, cálculos) serão preservadas integralmente. As alterações focam exclusivamente na camada de apresentação (UI).

## Proposed Changes

### 1. Fundação e Design System

Centralização de estilos e cores para garantir consistência em todo o app.

#### [MODIFY] [colors.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/values/colors.xml)
- Refinar a paleta: Azul-marinho (fundo), Grafite (cards), Ciano (ação), Violeta (IA).

#### [MODIFY] [themes.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/values/themes.xml)
- Padronizar raios de borda (16-20dp cards, 14-18dp botões).
- Redefinir estilos de botões (Primary, Secondary, Assistant, Neutral) removendo efeitos glossy.

#### [NEW] [drawables](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/drawable/)
- Criar novos backgrounds de botões e cards sem o efeito metálico exagerado.

---

### 2. Componentes Reutilizáveis

#### [NEW] [view_header_operacional.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/view_header_operacional.xml)
- Cabeçalho persistente mostrando Nome do Projeto e Status GNSS detalhado.

#### [NEW] [view_gnss_status.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/view_gnss_status.xml)
- Componente para exibir FIX, Satélites, Precisão e Perfil (Base/Rover).

---

### 3. Tela Principal (Operações de Campo)

#### [MODIFY] [activity_main.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/activity_main.xml)
- Substituir a lista de botões verticais por Cards modernos com ícones e descrições.
- Destacar o Assistente IA de forma técnica.

---

### 4. Levantamento Topográfico

#### [MODIFY] [activity_levantamento_topografico.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/activity_levantamento_topografico.xml)
- Reorganizar em seções: CONTEXTO, COLETA, DADOS e CAMPO.
- Implementar o botão "INICIAR COLETA" como ação primária azul-ciano.
- Agrupar ações rápidas (Ponto manual, voz).

---

### 5. SIG e Mapas

#### [MODIFY] [activity_sig.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/activity_sig.xml)
- Tornar o mapa protagonista (Fullscreen ou quase Fullscreen).
- Compactar barras de ferramentas e usar overlays discretos para status.

---

### 6. Assistente Operacional e Terraplenagem

#### [MODIFY] [activity_assistente_operacional.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/activity_assistente_operacional.xml)
- Organizar mensagens em cards com scroll independente.
- Input de chat robusto e moderno.

#### [MODIFY] [activity_terraplenagem.xml](file:///E:/CHATGPT_CODEX/APP_TOPOGRAFIA_COLETOR/APK_ARQUITETURA_COLETORA/APK_ARQUITETURA_OFICIAL/android/COLETORA_GNSS_RTK/app/src/main/res/layout/activity_terraplenagem.xml)
- Layout técnico focado em dados (Cotas, Volumes, Cortes).
- Implementar Empty States informativos.

## Verification Plan

### Manual Verification
- Implantar no dispositivo e verificar a legibilidade sob diferentes condições de brilho.
- Validar a navegação entre as telas modernizadas.
- Testar a responsividade em modo paisagem e em tablets.
- Garantir que o status GNSS continua sendo atualizado corretamente na nova barra de contexto.
