package com.victor.victorcria.novo.sites;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import com.victor.victorcria.novo.core.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
/** Selecionar imagens lidas do site (1.36): selecionar todas ou
 *  manualmente cada uma, na maior qualidade lida, e baixar so as
 *  escolhidas. Grade com reciclagem (GridView) e miniaturas
 *  reduzidas com cache limitado e poucas threads — lista grande
 *  nao estoura memoria nem derruba o app. Retorno por gesto. */
public final class ImagePickerScreen{
 private ImagePickerScreen(){}
 static final ExecutorService POOL=com.victor.victorcria.novo.core.ActionNet.executor(com.victor.victorcria.novo.core.ActionNet.Lane.IO);
 static final Map<String,Bitmap> CACHE=Collections.synchronizedMap(
  new LinkedHashMap<String,Bitmap>(64,0.75f,true){
   protected boolean removeEldestEntry(Map.Entry<String,Bitmap> e){
    return size()>60;}});
 static{ActionNet.registerCache("picker",level->CACHE.clear());}
 static final Set<String> thumbInFlight=Collections.synchronizedSet(new HashSet<>());
 // Grade + faixa de selecionadas pedem a mesma miniatura: todas
 // as vistas esperando recebem, nao so a primeira.
 static final Map<String,List<java.lang.ref.WeakReference<ImageView>>>
  THUMB_WAITERS=Collections.synchronizedMap(new HashMap<>());
 public static void show(Host h,List<String> urls,Runnable after){
  show(h,urls,after,"","");}
 public static void show(Host h,List<String> urls,Runnable after,
   String originTitle,String originUrl){
  showInternal(h,urls,after,originTitle,originUrl,false);}
 /** Escolher UMA imagem lida p/ virar inferior de inicio direto. */
 public static void showHomeLower(Host h,List<String> urls,
   String originTitle,String originUrl){
  showInternal(h,urls,null,originTitle,originUrl,true);}
 static void showInternal(Host h,List<String> urls,Runnable after,
   String originTitle,String originUrl,boolean homeLower){
  if(urls==null||urls.isEmpty()){h.toast("Nenhuma imagem lida ainda");return;}
  Context c=h.activity();Theme t=h.theme();
  final List<String> all=new ArrayList<>(new LinkedHashSet<>(urls));
  if(all.size()>ImageCollector.MAX_READ_TOTAL)
   all.subList(ImageCollector.MAX_READ_TOTAL,all.size()).clear();
  final LinkedHashSet<String> selected=homeLower?new LinkedHashSet<>()
   :new LinkedHashSet<>(all); // lote: todas; inferior: uma
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,homeLower?"Imagem inferior de início":"Selecionar imagens",28,true));
  final TextView count=Ui.sub(c,t,"");
  col.addView(count);
  // 1.68: miniaturas das SELECIONADAS sempre visiveis (faixa fixa
  // acima da grade), p/ conferir o lote antes de baixar.
  LinearLayout stripRow=new LinearLayout(c);
  stripRow.setOrientation(LinearLayout.HORIZONTAL);
  stripRow.setGravity(Gravity.CENTER_VERTICAL);
  HorizontalScrollView stripScroll=new HorizontalScrollView(c);
  stripScroll.setHorizontalScrollBarEnabled(false);
  stripScroll.addView(stripRow);
  col.addView(Ui.sub(c,t,"Selecionadas para baixar:"));
  col.addView(stripScroll,new LinearLayout.LayoutParams(-1,150));
  Runnable[] refreshStrip={null};
  refreshStrip[0]=()->{
   stripRow.removeAllViews();
   if(selected.isEmpty()){
    stripRow.addView(Ui.sub(c,t,"nenhuma ainda"));return;}
   int shown=0;
   for(String u:selected){
    if(shown>=60)break;shown++;
    ImageView thumb=new ImageView(c);
    thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
    thumb.setTag(u);
    Bitmap cached=CACHE.get(u);
    if(cached!=null)thumb.setImageBitmap(cached);else loadThumb(h,u,thumb);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(132,132);
    lp.setMargins(6,6,6,6);stripRow.addView(thumb,lp);}
   if(selected.size()>shown)
    stripRow.addView(Ui.text(c,t,"+"+(selected.size()-shown),18,true));};
  Runnable refreshCount=()->{count.setText(homeLower
   ?(selected.isEmpty()?"Toque numa imagem para usar como inferior de início"
     :"1 imagem escolhida · toque em outra para trocar")
   :selected.size()+" de "+all.size()
   +" selecionadas · toque numa imagem p/ marcar/desmarcar");
   refreshStrip[0].run();};
  refreshCount.run();
  GridView grid=new GridView(c);
  grid.setNumColumns(3);grid.setHorizontalSpacing(10);grid.setVerticalSpacing(10);
  grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
  int cell=c.getResources().getDisplayMetrics().widthPixels/3-24;
  BaseAdapter adapter=new BaseAdapter(){
   public int getCount(){return all.size();}
   public Object getItem(int i){return all.get(i);}
   public long getItemId(int i){return i;}
   public View getView(int i,View convert,ViewGroup parent){
    FrameLayout cellView;ImageView iv;TextView mark;
    if(convert instanceof FrameLayout&&convert.getTag() instanceof Object[]){
     cellView=(FrameLayout)convert;Object[] hold=(Object[])convert.getTag();
     iv=(ImageView)hold[0];mark=(TextView)hold[1];
    }else{
     cellView=new FrameLayout(c);
     iv=new ImageView(c);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
     iv.setBackgroundColor(t.dark?0xFF1C2738:0xFFE8EEF7);
     cellView.addView(iv,new FrameLayout.LayoutParams(-1,-1));
     mark=new TextView(c);mark.setTextSize(26);mark.setGravity(Gravity.CENTER);
     mark.setTextColor(0xFFFFFFFF);mark.setShadowLayer(14f,0f,4f,0x80000000);mark.setBackgroundColor(0x66000000);
     FrameLayout.LayoutParams mlp=new FrameLayout.LayoutParams(72,72,
      Gravity.TOP|Gravity.END);
     cellView.addView(mark,mlp);
     cellView.setTag(new Object[]{iv,mark});
    }
    cellView.setLayoutParams(new GridView.LayoutParams(-1,cell));
    String u=all.get(i);boolean on=selected.contains(u);
    mark.setText(on?"✓":"○");
    iv.setAlpha(on?1f:0.35f);
    iv.setTag(u);iv.setImageBitmap(null);
    Bitmap cached=CACHE.get(u);
    if(cached!=null)iv.setImageBitmap(cached);
    else loadThumb(h,u,iv);
    return cellView;
   }};
  grid.setAdapter(adapter);
  grid.setOnItemClickListener((parent,view,pos,id)->{
   String u=all.get(pos);
   if(homeLower){selected.clear();selected.add(u);}
   else if(selected.contains(u))selected.remove(u);else selected.add(u);
   adapter.notifyDataSetChanged();refreshCount.run();});
  Runnable downloadSelected=()->{
   if(selected.isEmpty()){h.toast("Selecione ao menos uma imagem");return;}
   if(homeLower)SitesScreen.downloadHomeLower(h,
    selected.iterator().next(),originUrl);
   else SitesScreen.chooseFolder(h,new ArrayList<>(selected),after,originTitle,originUrl);};
  LinearLayout row1=Ui.row(c);
  Button allBtn=Ui.pill(c,t,"Selecionar todas",v->{
   selected.addAll(all);adapter.notifyDataSetChanged();refreshCount.run();});
  Button noneBtn=Ui.pill(c,t,"Limpar",v->{
   selected.clear();adapter.notifyDataSetChanged();refreshCount.run();});
  row1.addView(allBtn,new LinearLayout.LayoutParams(0,-2,1));
  row1.addView(noneBtn,new LinearLayout.LayoutParams(0,-2,1));
  if(!homeLower)col.addView(row1); // inferior: uma imagem so
  Button downBtn=Ui.pill(c,t,homeLower?"▭ Usar como imagem inferior":"⬇ Baixar selecionadas",v->downloadSelected.run());
  col.addView(downBtn,new LinearLayout.LayoutParams(-1,-2));
  col.addView(grid,new LinearLayout.LayoutParams(-1,0,1));
  // Extras tambem no + desta pagina (nova tela, retorno por gesto)
  if(homeLower)h.setPlusOptions(
   new PlusOption("Usar como imagem inferior","▭",downloadSelected),
   new PlusOption("Limpar escolha","○",()->{
    selected.clear();adapter.notifyDataSetChanged();refreshCount.run();}));
  else h.setPlusOptions(
   new PlusOption("Baixar selecionadas","⬇",downloadSelected),
   new PlusOption("Selecionar todas","✓",()->{
    selected.addAll(all);adapter.notifyDataSetChanged();refreshCount.run();}),
   new PlusOption("Limpar seleção","○",()->{
    selected.clear();adapter.notifyDataSetChanged();refreshCount.run();}));
  h.show(col,homeLower?"Imagem inferior de início":"Selecionar imagens");
 }
 /** Miniatura reduzida (max 320px) fora da UI, bytes com teto:
  *  baixar a imagem cheia so p/ previa era caminho de OOM. */
 static void loadThumb(Host h,String u,ImageView iv){
  synchronized(THUMB_WAITERS){
   THUMB_WAITERS.computeIfAbsent(u,k->new ArrayList<>())
    .add(new java.lang.ref.WeakReference<>(iv));}
  if(!thumbInFlight.add(u))return; // mesma miniatura: um download so
  ActionNet.io("prefetch:thumb:"+u,()->{try{
   Bitmap bmp=null;
   try{
    // Redirect manual: cookie so no mesmo host (SitesScreen).
    HttpURLConnection cn=SitesScreen.openFollowing(u);
    if(cn.getResponseCode()>=200&&cn.getResponseCode()<300){
     InputStream in=cn.getInputStream();
     ByteArrayOutputStream bos=new ByteArrayOutputStream();
     byte[]buf=new byte[8192];int n;long total=0;
     while((n=in.read(buf))>0){total+=n;
      if(total>10L*1024*1024)break;bos.write(buf,0,n);}
     in.close();
     byte[] data=bos.toByteArray();
     BitmapFactory.Options bounds=new BitmapFactory.Options();
     bounds.inJustDecodeBounds=true;
     BitmapFactory.decodeByteArray(data,0,data.length,bounds);
     int sample=1;
     while(bounds.outWidth/sample>320||bounds.outHeight/sample>320)sample*=2;
     BitmapFactory.Options o=new BitmapFactory.Options();
     o.inSampleSize=sample;
     bmp=BitmapFactory.decodeByteArray(data,0,data.length,o);
    }
    cn.disconnect();
   }catch(Exception ignored){}
   if(bmp==null)return;
   CACHE.put(u,bmp);final Bitmap done=bmp;
   List<java.lang.ref.WeakReference<ImageView>> waiters;
   synchronized(THUMB_WAITERS){
    waiters=THUMB_WAITERS.remove(u);}
   if(waiters==null)waiters=Collections.singletonList(
    new java.lang.ref.WeakReference<>(iv));
   for(java.lang.ref.WeakReference<ImageView> ref:waiters){
    ImageView target=ref.get();if(target==null)continue;
    ImageLoader.deliverBatched(()->{
     if(u.equals(target.getTag())){
      target.setImageBitmap(done);
      if(target.isShown()&&target.getDrawable()!=null){
       target.getDrawable().setAlpha(0);
       Motion.alphaAnimator(a->{if(target.getDrawable()!=null)
        target.getDrawable().setAlpha(
         Math.round(255f*(Float)a.getAnimatedValue()));}).start();}}});}
   }finally{thumbInFlight.remove(u);
    synchronized(THUMB_WAITERS){
     // falha: limpa esperas p/ tentar de novo ao rolar
     if(!CACHE.containsKey(u))THUMB_WAITERS.remove(u);}} });
 }
}
