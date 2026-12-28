package com.victor.victorcria.novo.extras;
import android.app.*;import android.content.*;import android.graphics.*;import android.net.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import com.victor.victorcria.novo.folders.*;import com.victor.victorcria.novo.sites.*;
import java.net.URLEncoder;import java.util.*;
/** Telas trazidas do VICTOR CRIA (3.51.3) adaptadas: Aulas, Inspiração e Ajuda. Entram pelo botão + da
 *  inicial, tela nova, retorno por gesto; aparência atual intacta. */
public class ExtraScreens{
 static LinearLayout page(Host h,String title,String sub){
  LinearLayout col=Ui.col(h.activity());
  col.addView(Ui.text(h.activity(),h.theme(),title,28,true));
  if(sub!=null)col.addView(Ui.sub(h.activity(),h.theme(),sub));
  return col;}
 static EditText field(Host h,String hint,String value){
  EditText e=new EditText(h.activity());e.setHint(hint);e.setText(value);
  e.setTextColor(h.theme().text());e.setHintTextColor(h.theme().sub());Ui.readableShadow(e,h.theme());
  e.setBackgroundColor(Color.TRANSPARENT); // campo sem tile/borda, so texto + sombra difusa 50%
  e.setTypeface(h.theme().typeface(false));return e;}
 static void openSite(Host h,String url,String title){
  h.showNoFade(SitesScreen.browser(h,url),title);}

 /** Aulas: busca abre no app escolhido pelo dono (1.76, ex.: Morphe),
  *  favoritas e ideias. Busca/rolagem guardadas p/ voltar do app
  *  externo exatamente como estava. */
 public static View lessons(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=page(h,"Aulas","Buscar aulas de desenho");
  EditText q=field(h,"Assunto (ex.: anatomia gestual)",st.s("lessonsQuery",""));
  q.setSelection(q.getText().length());col.addView(q);
  final ScrollView[] scroller={null};
  Runnable saveState=()->{st.putS("lessonsQuery",q.getText().toString());
   if(scroller[0]!=null)st.putI("lessonsScroll",scroller[0].getScrollY());};
  final boolean[] pt={st.b("lessonsPt",true)};
  LinearLayout row=Ui.row(c);
  row.addView(Ui.pill(c,t,"Buscar",v->{String s=q.getText().toString().trim();
   if(s.isEmpty()){h.toast("Digite um assunto primeiro");return;}
   try{LessonLauncher.open(h,"https://www.youtube.com/results?search_query="
    +URLEncoder.encode(s+(pt[0]?" aula desenho português":" drawing tutorial"),"UTF-8"),saveState);}
   catch(Exception e){h.toast("Erro: "+e.getMessage());}}));
  row.addView(Ui.pill(c,t,pt[0]?"Português: sim":"Português: não",v->{
   saveState.run();st.putB("lessonsPt",!pt[0]);h.rebuild();}));
  col.addView(row);
  String appLabel=LessonLauncher.savedLabel(h);
  LinearLayout appRow=Ui.row(c);
  appRow.addView(Ui.pill(c,t,appLabel.isEmpty()
   ?"App das aulas: escolher":"App das aulas: "+appLabel,
   v->{saveState.run();LessonLauncher.choose(h,null,saveState);}));
  col.addView(appRow);
  col.addView(Ui.sub(c,t,appLabel.isEmpty()
   ?"Na primeira aula você escolhe o app (ex.: YouTube Morphe) e ele vira o padrão."
   :"As aulas abrem direto em "+appLabel+". Para voltar, gesto/botão de voltar ou apps recentes: você cai aqui, como deixou."));
  List<View> ideas=new ArrayList<>();int i=0;
  for(String s:new String[]{"gestual e movimento","anatomia humana","perspectiva","luz e sombra","mãos e pés","rosto e expressão","roupas e dobras","desenho de imaginação"}){
   final String topic=s;
   ideas.add(Icons.menuTile(c,t,"▶",topic,i++,v->{q.setText(topic);
    q.setSelection(q.getText().length());saveState.run();}));}
  PinterestMenu.section(c,t,col,"Ideias de pesquisa",ideas);
  List<String> favs=st.list("favLessons");
  if(!favs.isEmpty()){List<View> tiles=new ArrayList<>();int j=0;
   for(String f:favs){String[] parts=f.split("\t",2);final String url=parts.length>1?parts[1]:parts[0];
    tiles.add(Icons.menuTile(c,t,"★",parts[0],j++,v->{
     if(LessonLauncher.isYouTube(url))LessonLauncher.open(h,url,saveState);
     else openSite(h,url,"Aula");}));}
   PinterestMenu.section(c,t,col,"Favoritas",tiles);}
  h.setPlusOptions(new PlusOption("Salvar aula favorita","★",()->{
    EditText name=field(h,"Nome da aula","");EditText url=field(h,"Link do YouTube","");
    LinearLayout box=Ui.col(c);box.setPadding(28,8,28,4);box.addView(name);box.addView(url);
    Motion.showDialog(new AlertDialog.Builder(c).setTitle("Aula favorita").setView(box)
     .setPositiveButton("Salvar",(d,w)->{String u=url.getText().toString().trim();
      if(!u.startsWith("http")){h.toast("Link inválido");return;}
      List<String> f=st.list("favLessons");
      f.add((name.getText().toString().trim().isEmpty()?"Aula":name.getText().toString().trim())+"\t"+u);
      saveState.run();st.list("favLessons",f);h.rebuild();})
     .setNegativeButton("Cancelar",null));}),
   new PlusOption("Abrir YouTube","▶",()->
    LessonLauncher.open(h,"https://www.youtube.com",saveState)),
   new PlusOption("App das aulas","▶",()->
    {saveState.run();LessonLauncher.choose(h,null,saveState);}));
  ScrollView sv=Ui.scroll(c,col);scroller[0]=sv;
  int y=st.i("lessonsScroll",0);
  if(y>0)sv.post(()->sv.scrollTo(0,y));
  return sv;}

 /** Inspiração: tópico -> sugestões -> Google Imagens no app. */
 public static View inspiration(Host h){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=page(h,"Inspiração","Sugestões de busca para suas referências");
  EditText q=field(h,"Tópico (ex.: poses de luta)","");col.addView(q);
  col.addView(Ui.pill(c,t,"Gerar sugestões",v->{
   String topic=q.getText().toString().trim();
   if(topic.isEmpty()){h.toast("Digite um tópico primeiro");return;}
   h.show(inspirationResults(h,topic),"Inspiração");}));
  h.setPlus("Buscar no Google Imagens",()->openSite(h,"https://www.google.com/imghp","Google Imagens"));
  return Ui.scroll(c,col);}
 static View inspirationResults(Host h,String topic){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=page(h,"Inspiração","Sugestões para "+topic);
  String[] suffix={"referência desenho","pose referência","anatomia referência","character design","gestual","luz e sombra","roupa referência","expressão referência"};
  List<View> tiles=new ArrayList<>();int i=0;
  for(String s:suffix){final String query=topic+" "+s;
   tiles.add(Icons.menuTile(c,t,"⌕",query,i++,v->{
    try{openSite(h,"https://www.google.com/search?tbm=isch&q="+URLEncoder.encode(query,"UTF-8"),"Inspiração");}
    catch(Exception e){h.toast("Erro: "+e.getMessage());}}));}
  PinterestMenu.section(c,t,col,"Buscar imagens",tiles);
  h.setPlus("Nova inspiração",()->h.show(inspiration(h),"Inspiração"));
  return Ui.scroll(c,col);}

 /** Ajuda completa por seção (offline, dentro do app). */
 public static View help(Host h){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=page(h,"Ajuda","Como usar o VICTOR CRIA — funciona offline");
  // 1.89: Ajuda cobre cada pagina atual do app, uma secao
  // por pagina (incl. pagina nova da paleta, Estudando agora
  // em Pranchetas, temas claro/escuro e janelas flutuantes).
  String[][] sections={
   {"Início","Tela limpa: capa, foto de perfil, nome, foco, versão e imagem inferior. As funções ficam no botão +; tocar na imagem inferior não abre nada. Voltar de qualquer página é arrastar da borda ou o voltar do aparelho, um nível por vez, e cada página retorna onde você deixou."},
   {"Botão + e Funções","Na inicial, o + abre Funções com todas as páginas (Estudar, Descobrir, Conta e ajustes). Dentro de uma página, o + mostra as opções daquela página e Início por último. Página escolhida empilha sobre Funções: sair dela volta ao menu."},
   {"Janelas flutuantes","Opções, campos, confirmações e progresso abrem em janela flutuante grande, com desfoque real só dentro dela e a tela atrás nítida. Se as funções não couberem, a janela rola por dentro até a última. A intensidade do desfoque (0–100%, padrão 70%) fica em Temas · App inteiro · Janelas flutuantes."},
   {"Pastas","Grade das pastas com mosaico das miniaturas contidas, nome e contagem. Pelo +: nova pasta, estilo das pastas (quadrada, arredondada, redonda, panorâmica, detalhada), buscar pasta e ordenar (nome, mais/menos imagens). Segurar numa pasta traz abrir, selecionar, renomear e excluir. Pasta vazia criada por você fica até você excluir."},
   {"Pasta aberta","Imagens da pasta na organização escolhida (Pinterest é o padrão; também grade 2/3/4, lista e panorâmica, pelo + ou em Temas). Pasta grande só monta as miniaturas visíveis e recicla ao rolar, então rola leve mesmo com mil imagens. Pelo +: importar da galeria, selecionar imagens, buscar imagem pelo nome, ordenar e renomear/excluir a pasta. Segurar numa imagem abre o menu dela: gerar paleta da imagem, notas, renomear, girar, lixeira, prancheta, galeria, compartilhar e editar em outro app."},
   {"Selecionar imagens","Toque para selecionar várias da pasta; as selecionadas ficam sempre visíveis na faixa de cima. Pelo +: baixar/exportar em lote para a galeria ou pasta do aparelho, copiar para outra pasta do app, selecionar todas e limpar. Vale igual no seletor de imagens lidas de um site."},
   {"Visualizador de imagem","Imagem em tela cheia em alta resolução: pinça dá zoom, arrastar passeia, deslizar troca para a anterior/próxima (já pré-carregada). Segurar ou o + abre as opções da imagem, incluindo gerar paleta dela. GIF e WebP animado animam de verdade."},
   {"Pranchetas","Acima das miniaturas fica Estudando agora: até 6 estudos, só o nome e a cor da prioridade (vermelho alta, amarelo média, verde baixa), setas ↑ ↓ para organizar a ordem, toque num item para editar/excluir, Adicionar e Ordenar por prioridade. Abaixo, as pranchetas nos mesmos estilos das pastas pelo +; nova prancheta e importar também pelo +. Pranchetas do VICTOR CRIA entram pelo Backup."},
   {"Prancheta aberta","Canvas de referências (até 800 imagens): um dedo move a imagem, um dedo no vazio passeia, pinça dá zoom no foco sem perder qualidade. Toque seleciona e a alça redimensiona; segurar traz notas, camadas e gerar paleta; conectar liga imagens em árvore de ideias. Pelo +: adicionar das pastas/galeria, enquadrar tudo, zoom normal, girar tela, tempo de estudo e como usar (gestos)."},
   {"Sites salvos","Seus sites em miniatura com o conteúdo da página onde você estava (Pinterest é o padrão; logo é opção no +), nome no canto da miniatura. Pelo +: salvar site, salvar site de fontes e organização. Login e cookies ficam memorizados no aparelho."},
   {"Site aberto","Navegador dentro do app, sem filtro de conteúdo, com retorno ao ponto exato (página e rolagem). No + do site: ler/parar imagens da tela, baixar em lote ou selecionar manualmente na maior qualidade (pasta do app, galeria ou pasta do aparelho pelo ZArchiver), bloquear anúncios do site, recarregar, avançar, copiar link, abrir no navegador e Retornar ao app sem perder o caminho. Segurar numa imagem baixa direto. Fonte baixada de site de fontes pergunta onde guardar (FONTES, nova pasta, aparelho ou instalar no app)."},
   {"Cores","Roda de cores com harmonias e mesclas ao vivo em cartões de receita (nome, pontinhos numerados na ordem e fórmula com hex e pesos de cada resultado; 8 mesclas nas harmonias de 3 e 4 cores, 7 proporções na Complementar). Girar a roda atualiza os cartões no mesmo quadro. Pelo +: extrair paleta de imagem, paletas salvas, Paletas do usuário, mesclar cores, meu material, salvar harmonia e usar a harmonia nos Temas."},
   {"Paleta da imagem","Página própria e independente para coletar cores de uma foto: foto grande para analisar, até 20 cores coletadas em grade (toque copia o hex e usa a cor na roda) e até 20 cartões de mistura da paleta, sem duplicar. Salvar em Paletas do usuário guarda o cartão como sempre. Chega por Cores · Extrair paleta de imagem ou segurando em qualquer imagem e tocando Gerar paleta da imagem — sem alterar a imagem nem a pasta. Voltar retorna onde você estava."},
   {"Paletas salvas, Paletas do usuário e Meu material","Paletas salvas guarda suas paletas nomeadas (aplicar, renomear, excluir); Paletas do usuário é a pasta com os cartões gerados das paletas de imagem; Meu material guarda seus materiais e cores (lápis, tinta, papel). Mesclar cores mistura em camadas com ordem e intensidade e mostra as possibilidades."},
   {"Livros","Pasta de PDFs do aparelho escolhida pelo ZArchiver, com capas prontas antes de abrir e organizações 2×2, 3×3, 4×4, 6×6, lista e Pinterest pelo +. Tocar abre no leitor padrão da Xiaomi, sem copiar o arquivo; leitor interno opcional pelo +, guardando a página onde parou em cada livro."},
   {"Aulas","Buscar e favoritas abrem direto no app que você escolher uma vez na página de Aulas (ex.: YouTube Morphe), sem perguntar de novo; trocar ou limpar o padrão fica no botão App das aulas. Para voltar ao VICTOR CRIA, gesto/botão de voltar dentro do app ou apps recentes: a página de Aulas continua como você deixou, com a busca e a posição. Se o app escolhido sumir, abre o seletor normal do Android."},
   {"Inspiração","Digite um tópico e gere sugestões de busca de referência (pose, anatomia, roupa, expressão…); tocar numa sugestão abre o Google Imagens dentro do app, e as imagens baixam pelo caminho normal dos sites."},
   {"Temas","Claro (branco com rosa e azul-violeta pastel, textos pretos) e escuro (roxo profundo sobre preto, textos brancos): a imagem do tema é o fundo predominante e as cores gerais do app inteiro nascem dela. Foto de fundo sua predomina sobre a do tema, manda nas cores e não se perde ao trocar claro/escuro; remover volta ao fundo do tema. Organizado por página: fundo e nitidez, cores dos botões e paleta do app, foto de perfil, imagem inferior e gradiente dela, fontes instaladas pelo ZArchiver, tamanhos de botões/ícones/textos e miniaturas, animações e transições, e desfoque das janelas flutuantes. Texto é fixo pela cor do modo, com sombra difusa para ler sobre qualquer fundo."},
   {"Backup","Total leva mídias, dados e links (pastas e imagens, pranchetas com posições/conexões/tempo, paletas, temas, estudos e prioridades, sites, livros, perfil, lixeira e notas); parcial leva conta e links. Importar mescla sem apagar o que já existe, e backup antigo continua restaurando; backup do VICTOR CRIA também entra (pastas, pranchetas, sites). Com senha, o arquivo só abre com ela. Só o backup usa o gestor nativo (conta do Drive ou local) e Enviar p/ Drive vai pelo compartilhar. Backup não leva login/cookies nem a posição dos sites. Imagem é pela galeria; arquivos internos, pelo ZArchiver."},
   {"Perfil","Capa dissolvendo com transparência real atrás de foto, nome, foco, conta e estudo; foto, nome e foco editáveis, tempo de estudo, lixeira de 30 dias (restaurar ou apagar de vez) e pausa. Estudando agora fica na página de Pranchetas, acima das miniaturas. Capa, foto e imagem inferior em alta resolução."},
   {"Estatísticas de estudo","Tempo de prancheta de hoje e total, últimos 7 dias e pausa — contando o tempo real em cada prancheta aberta. Fica no + do Perfil."},
   {"Se o app fechar sozinho","O motivo fica guardado no aparelho em palavras simples e aparece na próxima abertura, com enviar/copiar para você mandar e corrigir na raiz. Nada é enviado sozinho, sem notificação e sem rodar em segundo plano. O relatório também fica aqui na Ajuda, em Relatório de falha."},
   {"Sobre e mudanças","Versão instalada e o registro de mudanças por versão ficam na página Sobre, pelo botão abaixo ou pelo + desta página."},
   {"Offline","Pastas, pranchetas, cores, livros já no aparelho, backup local e ajuda funcionam sem internet. Sites, aulas e inspiração precisam de conexão."}};
  for(String[] s:sections){
   col.addView(Ui.text(c,t,s[0],19,true));
   col.addView(Ui.sub(c,t,s[1]));}
  col.addView(Ui.sub(c,t,"Diagnóstico da rede: "+ActionNet.stats()));
  // 1.62: relatorio de falha guardado no aparelho.
  col.addView(Ui.text(c,t,"Relatório de falha",19,true));
  if(CrashReport.has(c)){
   col.addView(Ui.sub(c,t,"Há um relatório da última falha guardado "
    +"(versão, aparelho e onde quebrou, sem seus dados)."));
   col.addView(Ui.pill(c,t,"Enviar relatório de falha",
    v->{CrashReport.share(h);CrashReport.clear(c);h.rebuild();}));
   col.addView(Ui.pill(c,t,"Copiar relatório",
    v->CrashReport.copy(h)));
   col.addView(Ui.pill(c,t,"Apagar relatório",
    v->{CrashReport.clear(c);h.toast("Relatório apagado");h.rebuild();}));
  }else col.addView(Ui.sub(c,t,
   "Nenhuma falha registrada. Se o app fechar por um erro, o "
   +"relatório fica guardado aqui para você enviar."));
  col.addView(Ui.pill(c,t,"Sobre o VICTOR CRIA",
   v->h.show(about(h),"Sobre",()->about(h))));
  h.setPlusOptions(
   PlusOption.page("Sobre","◎",()->h.show(about(h),"Sobre",()->about(h))),
   new PlusOption("Início","⌂",()->h.go("Início")));
  return Ui.scroll(c,col);}

 /** Sobre (1.89): versao instalada + registro de mudancas por
  *  versao dentro do app (resumo; historico completo com a
  *  causa de cada correcao no README do repositorio). */
 public static View about(Host h){
  Context c=h.activity();Theme t=h.theme();
  LinearLayout col=page(h,"Sobre","VICTOR CRIA — estudo de desenho");
  String version="?";
  try{version=c.getPackageManager()
   .getPackageInfo(c.getPackageName(),0).versionName;}
  catch(Exception ignored){}
  col.addView(Ui.text(c,t,"Versão "+version,22,true));
  col.addView(Ui.sub(c,t,"App pessoal de estudo, feito para o "
   +"seu POCO M6 Pro 4G. Código e histórico completo: "
   +"github.com/victoroliveiranegocio-sudo/Victor-cria "
   +"(README.md, versão por versão)."));
  String[][] changes={
   {"1.89","Lote profissional: backup testado de ponta a ponta e corrigido (lixeira, pasta/prancheta vazia, tempo de estudo, notas e imagens homônimas voltam na restauração; importar de novo não duplica); biblioteca grande mais leve (proporções em cache, miniatura dimensionada à célula); erro em linguagem simples ao reabrir; Ajuda cobrindo cada página e esta página Sobre."},
   {"1.88","Mesclas da roda com 8 opções (3 e 4 cores) e 7 proporções na Complementar; paleta da imagem com até 20 cartões de mistura; página nova e independente da paleta da imagem; segurar em qualquer imagem gera a paleta dela."},
   {"1.87","Paleta da imagem de 14 para até 20 cores únicas, só cor realmente detectada."},
   {"1.86","Cantos das janelas flutuantes sem pontas quadradas: todas as camadas recortadas pelo mesmo canto arredondado."},
   {"1.85","Desfoque real do sistema só dentro das janelas flutuantes, fora nítido, regulador 0–100%."},
   {"1.84","Estudando agora mudou do Perfil para Pranchetas, acima das miniaturas: até 6 estudos, cor da prioridade e setas."},
   {"1.83","Identidades claro pastel (textos pretos) e escuro roxo profundo (textos brancos), cores gerais nascendo da imagem de fundo."},
   {"1.82","Capa do Perfil dissolvendo até ~62% da tela e capa/inferior/foto em alta resolução, sem teto de miniatura."},
   {"1.81–1.80","Janelas flutuantes grandes (88% da largura, rolagem interna) valendo para todas as páginas, sem exceção."},
   {"1.79–1.78","Paleta da imagem com mais cores e cartões de mistura; mesclas da roda como cartões de receita com fórmula."},
   {"1.77","Organização profissional do código e mapa de arquitetura, sem mudar comportamento."},
   {"1.76","Aulas abrem no app escolhido por você (ex.: Morphe) e voltam para a página como estava."},
   {"1.75","Desfoque das janelas regulável em Temas, com sombra a 50%."},
   {"1.74–1.73","Prancheta sem piscar e sem perder qualidade no zoom (alta resolução de verdade)."},
   {"1.72–1.70","Sites salvos mostrando o conteúdo da página; foto de perfil nítida; transições, ícones sem tile e Temas por página."}};
  col.addView(Ui.text(c,t,"O que mudou, versão por versão",19,true));
  for(String[] ch:changes){
   col.addView(Ui.text(c,t,ch[0],17,true));
   col.addView(Ui.sub(c,t,ch[1]));}
  h.setPlus("Início",()->h.go("Início"));
  return Ui.scroll(c,col);}
}
