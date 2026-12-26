# Arquitetura do VICTOR CRIA

Base única Java/Android, sem dependências externas. A otimização é
incremental e por camadas isoladas — nunca reescrever a base de uma
vez (risco de perder dados/funções e desconfigurar o visual).

## Camadas (pacote único, fronteiras por responsabilidade)

- **Visual**: `Ui`, `UiPalette`, `UiChrome`, `GlassDrawable`,
  `FrostedGlass`, `Design`, `Appearance`, `ThemeApplier`,
  `AppIcons`, `GeneratedIconSets`, `InstalledIconPacks`.
  Só desenha; não navega nem grava dados.
- **Navegação**: `MainActivity` (casca), `NavStack`,
  `MainMenuViews`, `GlassNavBar`, `SplashScreen`, `TabsController`,
  `Motion`/`MotionCurves`/`TransitionAnim` (um relógio só).
- **Telas**: `ProfileTab`, `ThemeStore`, `Folder*`, `Reader*`,
  `Board*`, `ColorsController`, `Viewer*`, `SocialBrowser`.
  Cada tela entra por caminho próprio e isolado.
- **Dados**: `Store`, `Backup*`, `Drive*`, `SecretBox`,
  `SocialSessionStore`. Formato salvo só muda com migração e
  round-trip no backup.
- **Mídia**: `ThumbLoader`, `ThumbPool`, `CacheLimits`,
  `ImageUtil`. Cache com teto, prioridade ao visível.

## Regras de refatoração segura

1. Uma camada por lote; visual não muda em lote de dados e vice-versa.
2. Extrair antes de mover: classe nova no mesmo pacote primeiro,
   subpacote só quando a fronteira estiver provada por teste.
3. Todo defeito corrigido vira regra na trava (`tools/verificar.sh`)
   apontando para a fonte real, nunca para função morta.
4. Sincronizar com o repositório antes de construir; versão sempre
   maior que a do repositório e a instalada.
5. Sem APK parcial: varredura, trava, testes e build de conferência
   antes de entregar.
