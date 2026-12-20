# Mascotes instaláveis (.vcmascote)

Pacote de emoções do mascote de pausas, instalado pelo botão
"+ mascotes" no Perfil — caminho isolado igual ao das fontes
("+ fontes") e dos ícones ("+ ícones"), validado antes de aplicar.

## Formato

ZIP com extensão `.vcmascote`:

- `mascote.json` — `{"formato":"victor-cria-mascote","versao":1,"nome":"...","descricao":"..."}`
- Um GIF animado **com fundo transparente** por emoção, nomeado
  pela chave da emoção: `feliz.gif`, `cansado.gif`,
  `chamando-atencao.gif`, `comemorando.gif`, `dormindo.gif`,
  `pausa-interrompida.gif`, `impaciente.gif`, `bravo.gif`.

Regras: só essas entradas; GIF de verdade (magic, 32–1024 px,
2–240 quadros, flag de transparência), até 10 MB por GIF e 96 MB
o pacote. Emoção que o pacote não traz cai para o mascote atual
(Xereka/Patôncio, mesmo personagem em todas as emoções).

## GIF solto e sites sem fundo

Um GIF ou WebP animado transparente solto (do celular ou baixado de GIPHY
Stickers, Tenor Stickers ou Pixabay GIFs dentro do app) pergunta
a emoção e entra no pacote "Meus GIFs". GIF opaco ou parado é
recusado. Uso pessoal: respeite os direitos de quem criou o GIF.

## Criar novo mascote (emoção por emoção)

Em "+ mascotes" → "Emoções e criar novo mascote", tocar numa
emoção abre a galeria do celular para escolher um GIF ou WebP animado transparente
dela (validado igual: animado, sem fundo, até 10 MB), com prévia na
tela. No fim, dar um nome e tocar em "Criar novo mascote" salva o
mascote no Perfil, ao lado de XEREKA/PATÔNCIO, já em uso; emoção
não escolhida cai para o mascote atual. O rascunho sobrevive à ida
à galeria e não entra no backup — só o mascote criado entra.

O botão "apagar mascotes", depois do "+ mascotes" no Perfil, apaga
os mascotes do usuário (criados e instalados), com confirmação; se
o apagado estava em uso, volta o mascote embutido escolhido.
XEREKA e PATÔNCIO são do app e nunca são apagados.

Limite da fileira: até **4 mascotes do usuário** (criados ou
instalados) ao lado de XEREKA/PATÔNCIO, que não contam. Com 4,
criar ou instalar outro é recusado com orientação para apagar
algum antes; atualizar um já salvo (ex.: adicionar emoção ao
"Meus GIFs") continua podendo. Backup antigo com mais de 4
restaura inteiro, sem perder mascote — só não entra novo até
apagar até voltar ao limite.

## Escalada de paciência

Cada lembrete adiado/ignorado muda a animação: chamando atenção
→ pausa interrompida → impaciente → bravo, cada vez mais rápido;
tempo com a pausa interrompida também sobe o estágio. Pausa
feita comemora; durante a pausa o mascote dorme no Perfil.

Pacotes instalados e a escolha entram no backup completo
(pasta `mascotes/`), com validação e rollback na restauração.
Exemplo pronto: `exemplos/mascote-exemplo.vcmascote`.
