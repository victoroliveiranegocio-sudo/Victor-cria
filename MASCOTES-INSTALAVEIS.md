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
2–240 quadros, flag de transparência), até 3 MB por GIF e 16 MB
o pacote. Emoção que o pacote não traz cai para o mascote atual
(Xereka/Patôncio, mesmo personagem em todas as emoções).

## GIF solto e sites sem fundo

Um GIF transparente solto (do celular ou baixado de GIPHY
Stickers, Tenor Stickers ou Pixabay GIFs dentro do app) pergunta
a emoção e entra no pacote "Meus GIFs". GIF opaco ou parado é
recusado. Uso pessoal: respeite os direitos de quem criou o GIF.

## Escalada de paciência

Cada lembrete adiado/ignorado muda a animação: chamando atenção
→ pausa interrompida → impaciente → bravo, cada vez mais rápido;
tempo com a pausa interrompida também sobe o estágio. Pausa
feita comemora; durante a pausa o mascote dorme no Perfil.

Pacotes instalados e a escolha entram no backup completo
(pasta `mascotes/`), com validação e rollback na restauração.
Exemplo pronto: `exemplos/mascote-exemplo.vcmascote`.
