# Geração por IA — fundos sob medida

Na loja de temas, em **Fundo da tela → ✨ Geração por IA**, ficam os
fundos de fundo gerados sob medida pelo Muse.

## Como funciona (arquitetura honesta)

O app **não tem conexão direta com o Muse nem chave de API** — não
há chave embutida nem geração instantânea dentro do app. O fluxo é:

1. Você escreve o que quer no campo de prompt.
2. **Pedir ao Muse (só o texto)** ou **Pedir com imagem de
   referência + texto**: o app monta o pedido (vertical 9:16, centro
   calmo para ícones/textos legíveis, sem texto/logo/marca d'água) e
   compartilha para a conversa com o Muse (app ou WhatsApp). O pedido
   também fica copiado, caso precise colar.
3. Quando a imagem ficar pronta na conversa, salve no celular e use
   **Instalar imagem gerada do celular**: ela é validada (JPG/PNG/WEBP,
   imagem de verdade, teto de 16 MB) e guardada na pasta
   **GERAÇÃO POR IA**.
4. Toque num fundo da pasta para aplicar. O desfoque é a mesma barra
   do fundo da galeria, logo abaixo da seção — a galeria continua
   funcionando do mesmo jeito de sempre.

Download nomeado para o app (`.vcfundo` ou caminho `geracao-ia`)
dentro dos sites também cai direto na pasta, validado, sem mexer na
página nem no download de imagens comum.

## Pré-instalados

Quatro fundos gerados já vêm dentro do app, aplicáveis de cara:

- **Petróleo noturno** — petróleo profundo, natureza fosca à noite
- **Pastel azul/roxo** — amanhecer pastel
- **Mono preto** — preto mínimo, uma curva de luz
- **Vidro escuro** — vidro fumê com reflexos petróleo e âmbar

Pré-instalado não se apaga. Fundo instalado por você pode ser apagado
na própria seção (com confirmação); apagar o que está em uso mantém o
fundo atual na tela, só o arquivo sai da pasta.

## Backup

Os fundos instalados entram no backup completo em `geracao-ia/`
(registro + imagens) e voltam na restauração com validação e
rollback. Backup antigo, sem a pasta, limpa os instalados — os
pré-instalados continuam, pois são parte do app.
