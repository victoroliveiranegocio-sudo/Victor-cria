package com.victor.victorcria.novo.core;
import android.content.Context;import android.view.View;import android.view.ViewGroup;
import android.widget.ScrollView;import java.util.*;
/** Grade virtualizada com reciclagem (1.62): a lista pode ter
 *  milhares de itens, mas so existem vistas dos itens visiveis
 *  (mais uma folga de rolagem). As posicoes sao pre-calculadas
 *  pelo adaptador, entao a altura total e a rolagem sao as mesmas
 *  de montar tudo — abrir, rolar rapido ate o fim e voltar ao
 *  ponto guardado nao mudam, so o custo. Vista que sai da janela
 *  volta para a piscina e e reaproveitada (rebind) em outro item;
 *  quem amarra imagem/clique no bind precisa trocar tudo no
 *  rebind (ImageLoader.into ja descarta resultado de vista que
 *  trocou de imagem pelo token).
 *  Vive dentro do ScrollView da pagina: ouve a rolagem dele e
 *  mantem a janela em volta do que esta na tela. */
public class VirtualGrid extends ViewGroup{
 public interface Adapter{
  int count();
  /** x,y,largura,altura do item dentro da grade. */
  int[] rect(int i);
  int totalHeight();
  View create();
  void bind(View v,int i);
 }
 static final int OVERSCAN_PX=1400; // folga acima/abaixo da tela
 static final int MAX_POOL=64;
 private final Adapter adapter;
 private final Map<Integer,View> active=new HashMap<>();
 // Indice fora da tag da vista: ImageLoader.into usa a tag da
 // ImageView como token anti-troca; compartilhar derrubaria.
 private final Map<View,Integer> indexOf=new IdentityHashMap<>();
 private final Deque<View> pool=new ArrayDeque<>();
 private ScrollView scroller;
 private final android.view.ViewTreeObserver.OnScrollChangedListener scrollCb=this::queueWindow;
 private boolean windowQueued=false;
 public VirtualGrid(Context c,Adapter a){
  super(c);adapter=a;
  setClipChildren(false);setClipToPadding(false);
 }
 public int activeCount(){return active.size();}
 /** Reamarra as vistas visiveis (ex.: selecionar todas). */
 public void refresh(){
  for(Map.Entry<Integer,View> e:active.entrySet())
   adapter.bind(e.getValue(),e.getKey());}
 protected void onMeasure(int wSpec,int hSpec){
  int w=MeasureSpec.getSize(wSpec);
  setMeasuredDimension(w,Math.max(0,adapter.totalHeight()));
  for(View v:active.values()){
   Integer boxed=indexOf.get(v);if(boxed==null)continue;
   int i=boxed;
   int[] r=adapter.rect(i);
   v.measure(MeasureSpec.makeMeasureSpec(r[2],MeasureSpec.EXACTLY),
    MeasureSpec.makeMeasureSpec(r[3],MeasureSpec.EXACTLY));}
 }
 protected void onLayout(boolean changed,int l,int t,int r,int b){
  for(Map.Entry<Integer,View> e:active.entrySet()){
   int[] rc=adapter.rect(e.getKey());
   e.getValue().layout(rc[0],rc[1],rc[0]+rc[2],rc[1]+rc[3]);}
  queueWindow();
 }
 protected void onAttachedToWindow(){
  super.onAttachedToWindow();
  scroller=findScroller();
  // OnScrollChangedListener (nao setOnScrollChangeListener): nao
  // rouba o ouvinte que a pagina ja tinha no ScrollView dela.
  if(scroller!=null)
   scroller.getViewTreeObserver().addOnScrollChangedListener(scrollCb);
  queueWindow();
 }
 protected void onDetachedFromWindow(){
  // Pagina retida embaixo de outra: solta as vistas p/ piscina
  // (nada fica segurando bitmap fora da tela) e para de ouvir.
  if(scroller!=null){
   try{scroller.getViewTreeObserver()
    .removeOnScrollChangedListener(scrollCb);}catch(Exception ignored){}
   scroller=null;}
  recycleAll();
  super.onDetachedFromWindow();
 }
 private ScrollView findScroller(){
  View p=(View)getParent();
  while(p!=null){
   if(p instanceof ScrollView)return (ScrollView)p;
   p=p.getParent() instanceof View?(View)p.getParent():null;}
  return null;
 }
 /** Topo desta grade dentro do conteudo rolavel. */
 private int topInContent(){
  int top=getTop();View p=(View)getParent();
  while(p!=null&&!(p instanceof ScrollView)){
   top+=p.getTop();
   p=p.getParent() instanceof View?(View)p.getParent():null;}
  return top;
 }
 private void queueWindow(){
  if(windowQueued||!isAttachedToWindow())return;
  windowQueued=true;
  post(()->{windowQueued=false;updateWindow();});
 }
 /** Janela visivel + folga: cria/recicla so o que entra nela. */
 void updateWindow(){
  if(!isAttachedToWindow())return;
  int viewTop,viewBottom;
  if(scroller!=null){
   int base=topInContent();
   viewTop=scroller.getScrollY()-base-OVERSCAN_PX;
   viewBottom=scroller.getScrollY()-base
    +scroller.getHeight()+OVERSCAN_PX;
  }else{
   int sh=getResources().getDisplayMetrics().heightPixels;
   viewTop=-OVERSCAN_PX;viewBottom=sh+OVERSCAN_PX;
  }
  int n=adapter.count();
  // Sai da janela: volta p/ piscina.
  Iterator<Map.Entry<Integer,View>> it=active.entrySet().iterator();
  while(it.hasNext()){
   Map.Entry<Integer,View> e=it.next();
   int[] r=adapter.rect(e.getKey());
   if(r[1]+r[3]<viewTop||r[1]>viewBottom){
    indexOf.remove(e.getValue());
    removeView(e.getValue());
    if(pool.size()<MAX_POOL)pool.addLast(e.getValue());
    it.remove();}}
  // Entra na janela: reaproveita da piscina ou cria.
  for(int i=0;i<n;i++){
   if(active.containsKey(i))continue;
   int[] r=adapter.rect(i);
   if(r[1]+r[3]<viewTop||r[1]>viewBottom)continue;
   View v=pool.pollFirst();
   if(v==null)v=adapter.create();
   indexOf.put(v,i);
   adapter.bind(v,i);
   active.put(i,v);
   addView(v,new LayoutParams(r[2],r[3]));
   v.measure(MeasureSpec.makeMeasureSpec(r[2],MeasureSpec.EXACTLY),
    MeasureSpec.makeMeasureSpec(r[3],MeasureSpec.EXACTLY));
   v.layout(r[0],r[1],r[0]+r[2],r[1]+r[3]);
  }
 }
 private void recycleAll(){
  for(View v:active.values()){
   indexOf.remove(v);
   removeView(v);
   if(pool.size()<MAX_POOL)pool.addLast(v);}
  active.clear();
 }
}
