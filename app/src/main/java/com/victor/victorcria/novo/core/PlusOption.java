package com.victor.victorcria.novo.core;
/** Uma opcao da janela do botao + da pagina atual. O MainActivity junta
 *  as opcoes da pagina com "Inicio" e mostra a janela; nenhuma pagina
 *  precisa conhecer o rodape (que nao existe mais).
 *  1.61: opcao que ABRE PAGINA (page) mantem o menu Funcoes embaixo
 *  na pilha — sair da pagina escolhida volta ao MENU, nao a inicial
 *  (pedido dele). Acao/dialogo/seletor continua voltando a pagina
 *  antes de executar, como sempre. */
public class PlusOption{
 public final String label,glyph;public final Runnable action;
 public final boolean opensPage;
 public PlusOption(String label,Runnable action){this(label,"✦",action);}
 public PlusOption(String label,String glyph,Runnable action){
  this(label,glyph,action,false);}
 private PlusOption(String label,String glyph,Runnable action,boolean page){
  this.label=label;this.glyph=glyph;this.action=action;
  this.opensPage=page;}
 /** Opcao do + que abre outra pagina: menu fica embaixo na pilha. */
 public static PlusOption page(String label,String glyph,Runnable action){
  return new PlusOption(label,glyph,action,true);}
}
