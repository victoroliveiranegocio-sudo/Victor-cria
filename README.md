# VICTOR CRIA

Ambiente pessoal de estudo de desenho para Android: bancos de referência
com abas próprias por site, pastas de imagens, pranchetas, aulas,
paletas de cor, livros/PDF, tempo de estudo com pausas e backup completo.

## Identidade (nunca mudar)

- `applicationId`: `com.victor.victorcria.novo`
- Assinatura: chave definitiva guardada fora do repositório; no GitHub
  Actions ela vem dos Secrets `VICTORCRIA_KEYSTORE_BASE64`,
  `VICTORCRIA_KEYSTORE_PASSWORD`, `VICTORCRIA_KEY_ALIAS` e
  `VICTORCRIA_KEY_PASSWORD`. Sem esses Secrets, o Actions não gera APK.
- Atualização por cima só funciona com mesmo `applicationId`, mesma
  assinatura e `versionCode` maior.

## Build

- Android Gradle Plugin 8.5.2, Gradle 8.7, Java 17
- `minSdk 26`, `targetSdk 34`, `compileSdk 34`
- Release: `gradle assembleRelease` (workflow `Gerar APK` no Actions)
- Antes de cada build local: `bash tools/verificar.sh`
  (trava anti-regressão: identidade, versão crescente e correções
  que não podem voltar)

## Estrutura

- `app/src/main/java/com/victor/victorcria/` — código do app
  - `MainActivity` — telas e navegação
  - `Store` — dados locais (`data.json`, salvamento agrupado fora da UI)
  - `BackupUtil` / `DriveBackup` — backup completo e no Google Drive
  - `NetUtil` — rede, coleta de imagens e busca de aulas
  - `AdBlock` — bloqueio de anúncios/rastreadores dos sites salvos
  - `ZoomImageView`, `BoardView`, `PerspectiveView` — views próprias
- `tools/verificar.sh` — verificações pré-build
- `CHANGELOG.md` — histórico de versões

## Dados e backup

Os dados ficam no armazenamento interno do app. O backup completo
exporta dados e mídias em um `.zip` restaurável em qualquer versão
assinada com a chave atual. Login/cookies dos sites não fazem parte
do backup.
