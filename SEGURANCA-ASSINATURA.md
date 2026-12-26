# Segurança: chave de assinatura e CI

> Este arquivo NÃO contém nenhum valor secreto — só o procedimento.
> Nunca cole aqui (nem em commit, chat ou e-mail) a chave, senhas ou
> o conteúdo dos Secrets.

## Por que a chave é insubstituível

O Android só instala atualização por cima se o APK novo for assinado
com a **mesma chave** do instalado. Perder a chave = nenhum APK novo
instala por cima; o caminho passa a ser backup completo no app,
desinstalar, instalar a versão de chave nova e restaurar o backup
(foi o que aconteceu na migração antiga). Vazar a chave = outra
pessoa pode assinar APK "atualização" que o celular aceita por cima.

O que precisa de cópia segura (4 itens):

1. O arquivo da keystore (`.keystore`/`.jks`) — hoje guardado fora
   do repositório, na pasta de assinatura do computador de trabalho.
2. A senha da keystore.
3. O alias da chave.
4. A senha da chave.

No GitHub, esses 4 itens vivem como Secrets do repositório (só os
nomes; os valores nunca aparecem no código):

- `VICTORCRIA_KEYSTORE_BASE64` (keystore em base64)
- `VICTORCRIA_KEYSTORE_PASSWORD`
- `VICTORCRIA_KEY_ALIAS`
- `VICTORCRIA_KEY_PASSWORD`

## Cópia segura (fazer uma vez, conferir de tempos em tempos)

Regra: **duas cópias, em lugares diferentes, uma delas offline** —
e as senhas nunca em texto puro junto do arquivo.

- [ ] Cópia 1 (offline): keystore num pendrive/cartão guardado em
      lugar físico seguro, fora do computador de trabalho.
- [ ] Cópia 2: keystore como anexo num gerenciador de senhas
      (ou arquivo cifrado com senha forte, ex. 7z com AES-256,
      guardado em nuvem) — nunca solta em Drive/e-mail/chat.
- [ ] Senhas da keystore e da chave + alias: só dentro do
      gerenciador de senhas, em item próprio. Não no mesmo arquivo
      de texto da cópia, não em foto/print, não em conversa.
- [ ] Conferir que a cópia abre (verificação abaixo) **antes** de
      confiar nela. Cópia nunca testada não é cópia.
- [ ] Nada disso entra no repositório: o `.gitignore` já barra
      `*.keystore`/`*.jks`; não force o contrário.

## Verificar uma cópia (sem expor valor nenhum)

Impressão digital do certificado na cópia (pede a senha da keystore
no terminal; ela não fica gravada):

```bash
keytool -list -v -keystore <copia-da-keystore> -alias <alias>
# anote a linha "SHA-256:" do certificado
```

Compare com a do APK atual publicado:

```bash
apksigner verify --print-certs app-release.apk
# linha "Signer #1 certificate SHA-256 digest:"
```

Iguais = a cópia é a chave certa. A impressão digital (SHA-256 do
certificado) é pública — pode anotar/comparar sem risco.

## Se precisar restaurar (computador novo / Secrets apagados)

1. Recupere keystore + senhas + alias da cópia segura.
2. Recrie os 4 Secrets no GitHub (Settings → Secrets and variables
   → Actions) com os nomes exatos acima; o base64 é do arquivo da
   keystore inteiro.
3. Para build local, aponte as variáveis que o `app/build.gradle`
   lê (`VICTORCRIA_KEYSTORE_PATH`, `VICTORCRIA_KEYSTORE_PASSWORD`,
   `VICTORCRIA_KEY_ALIAS`, `VICTORCRIA_KEY_PASSWORD`) — sem elas o
   release sai sem assinatura de propósito, nunca com chave debug.
4. Rode o workflow e confira a assinatura do APK gerado
   (`apksigner verify --print-certs`) contra a impressão anotada
   antes de publicar para os usuários.

## Se a chave vazar ou houver suspeita

1. Apague/rotacione os 4 Secrets na hora (para o CI de assinar com
   ela) — mas saiba: chave vazada continua válida para quem copiou;
   não existe revogação que o Android dos usuários consulte aqui.
2. Gere uma chave nova e trate como migração: avise os usuários
   para fazer backup completo no app, desinstalar, instalar a
   versão nova e restaurar. Sem esse passo, a atualização não
   instala por cima.
3. Nunca reutilize as senhas antigas na chave nova.

## CI: actions pinadas por SHA

Em `.github/workflows/build-apk.yml`, cada `uses:` aponta para o
SHA completo do commit da action, com a versão em comentário
(ex.: `actions/checkout@<sha> # v4`). Tag (`@v4`) é móvel: quem
controla o repositório da action pode apontá-la para código novo
sem aviso, e esse código roda com acesso aos Secrets de assinatura.
SHA é imutável.

Para atualizar uma action:

1. No GitHub, abra o repositório da action e resolva a tag desejada
   para o commit (página da tag/release, ou
   `git ls-remote https://github.com/<dono>/<repo> refs/tags/<tag>`).
2. Troque só o SHA no workflow, mantendo/atualizando o comentário
   de versão.
3. Rode o workflow uma vez (manual) e confira build + assinatura
   antes de considerar a troca boa.

A trava (`tools/verificar.sh`) falha se algum `uses:` voltar a usar
tag/branch em vez de SHA de 40 caracteres.
