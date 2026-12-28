package com.victor.victorcria.novo.books;
import android.app.*;import android.content.*;import android.graphics.*;
import android.graphics.pdf.*;import android.net.*;import android.os.*;
import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.concurrent.*;
/** Leitor interno de PDF (1.38), opcional e simples: paginas com
 *  PdfRenderer renderizadas fora da UI, anterior/proxima, ir para
 *  pagina e onde parou guardado por livro (chave "pdfpage:<uri>").
 *  Tela nova, retorno por gesto/voltar. Nao troca o padrao: tocar
 *  num livro continua abrindo no leitor da Xiaomi, salvo se ele
 *  ligar "Leitor interno ao tocar" no + de Livros (segurar num
 *  livro tambem abre aqui). */
public final class PdfReaderScreen{
 private PdfReaderScreen(){}
 static final ExecutorService POOL=com.victor.victorcria.novo.core.ActionNet.executor(com.victor.victorcria.novo.core.ActionNet.Lane.INTERACTIVE); // pagina atual nao espera miniaturas
 public static void open(Host h,Uri doc,String name){
  h.show(build(h,doc,name),"Leitor: "+name,()->build(h,doc,name));}
 public static View build(Host h,Uri doc,String name){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,name==null?"Livro":name,22,true));
  TextView status=Ui.sub(c,t,"Abrindo…");
  col.addView(status);
  ImageView pageView=new ImageView(c);
  pageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
  pageView.setAdjustViewBounds(true);
  ScrollView pageScroll=new ScrollView(c);
  pageScroll.addView(pageView,new ScrollView.LayoutParams(-1,-2));
  col.addView(pageScroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout row=Ui.row(c);
  Button prev=Ui.pill(c,t,"← Anterior",null);
  Button next=Ui.pill(c,t,"Próxima →",null);
  row.addView(prev,new LinearLayout.LayoutParams(0,-2,1));
  row.addView(next,new LinearLayout.LayoutParams(0,-2,1));
  col.addView(row);
  // Estado do leitor desta tela (nada estatico: outra tela nao vaza).
  final ParcelFileDescriptor[] pfd={null};
  final PdfRenderer[] renderer={null};
  final int[] pageCount={0};
  final int[] page={Math.max(0,st.i("pdfpage:"+doc,0))};
  final boolean[] closed={false};
  final int[] renderGen={0};
  final Bitmap[] current={null};
  Runnable closeAll=()->{
   closed[0]=true;renderGen[0]++;
   try{if(renderer[0]!=null)renderer[0].close();}catch(Exception ignored){}
   try{if(pfd[0]!=null)pfd[0].close();}catch(Exception ignored){}
   renderer[0]=null;pfd[0]=null;};
  final boolean[] needsReopen={false};
  final Runnable[] openFile={null};
  // Fecha renderer/descritor ao sair da tela; se a tela retida
  // voltar (pilha de navegacao), reabre na pagina guardada.
  col.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){
    if(needsReopen[0]&&openFile[0]!=null){
     needsReopen[0]=false;closed[0]=false;openFile[0].run();}}
   public void onViewDetachedFromWindow(View v){
    needsReopen[0]=true;closeAll.run();}});
  final Runnable[] showPage={null};
  showPage[0]=()->{
   if(closed[0])return;
   if(renderer[0]==null){status.setText("Não consegui abrir este PDF aqui. Use o leitor da Xiaomi pelo +.");return;}
   if(pageCount[0]<=0){status.setText("PDF sem páginas legíveis.");return;}
   page[0]=Math.max(0,Math.min(pageCount[0]-1,page[0]));
   st.putI("pdfpage:"+doc,page[0]); // onde parou
   status.setText("Página "+(page[0]+1)+" de "+pageCount[0]);
   prev.setEnabled(page[0]>0);
   next.setEnabled(page[0]<pageCount[0]-1);
   final int target=page[0];
   final int gen=++renderGen[0];
   final int width=Math.max(720,
    c.getResources().getDisplayMetrics().widthPixels);
   POOL.execute(()->{
    Bitmap bmp=null;
    synchronized(PdfReaderScreen.class){
     // PdfRenderer nao e thread-safe: uma pagina por vez.
     if(closed[0]||renderer[0]==null||gen!=renderGen[0])return;
     PdfRenderer.Page pg=null;
     try{
      pg=renderer[0].openPage(target);
      int w=Math.min(1600,width);
      int hh=Math.max(200,Math.min(2400,
       Math.round(w*(float)pg.getHeight()/Math.max(1,pg.getWidth()))));
      bmp=Bitmap.createBitmap(w,hh,Bitmap.Config.ARGB_8888);
      bmp.eraseColor(Color.WHITE);
      pg.render(bmp,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
     }catch(Exception e){bmp=null;}
     finally{if(pg!=null)try{pg.close();}catch(Exception ignored){}}
    }
    final Bitmap done=bmp;
    pageView.post(()->{
     if(closed[0]||gen!=renderGen[0])return;
     if(done==null){status.setText("Não consegui desenhar a página "+(target+1)+".");return;}
     Bitmap old=current[0];current[0]=done;
     pageView.setImageBitmap(done);
     if(old!=null&&pageView.getDrawable()!=null){
      pageView.getDrawable().setAlpha(0);
      Motion.alphaAnimator(a->{if(pageView.getDrawable()!=null)
       pageView.getDrawable().setAlpha(
        Math.round(255f*(Float)a.getAnimatedValue()));}).start();}
     pageScroll.scrollTo(0,0);
     if(old!=null&&old!=done)old.recycle();
    });
   });
  };
  prev.setOnClickListener(v->{if(page[0]>0){page[0]--;showPage[0].run();}});
  next.setOnClickListener(v->{
   if(page[0]<pageCount[0]-1){page[0]++;showPage[0].run();}});
  Runnable goToPage=()->{
   EditText e=new EditText(c);
   e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
   e.setHint("Página (1 a "+Math.max(1,pageCount[0])+")");
   e.setText(""+(page[0]+1));e.setSelection(e.getText().length());
   Motion.showDialog(new AlertDialog.Builder(c)
    .setTitle("Ir para a página").setView(e)
    .setPositiveButton("Ir",(d,w)->{
     try{int n=Integer.parseInt(e.getText().toString().trim());
      page[0]=n-1;showPage[0].run();}
     catch(Exception ex){h.toast("Número de página inválido");}})
    .setNegativeButton("Cancelar",null));};
  h.setPlusOptions(
   new PlusOption("Ir para a página","▦",goToPage),
   new PlusOption("Voltar ao começo","↩",()->{page[0]=0;showPage[0].run();}),
   new PlusOption("Abrir no leitor da Xiaomi","▤",()->PdfOpener.open(h,doc)));
  // Abre o arquivo fora da UI; a pagina guardada e a primeira mostrada.
  openFile[0]=()->POOL.execute(()->{
   ParcelFileDescriptor fd=null;PdfRenderer r=null;int count=0;
   try{
    fd=c.getContentResolver().openFileDescriptor(doc,"r");
    if(fd!=null){r=new PdfRenderer(fd);count=r.getPageCount();}
   }catch(Exception e){r=null;count=0;}
   final ParcelFileDescriptor ffd=fd;final PdfRenderer fr=r;
   final int fcount=count;
   col.post(()->{
    if(closed[0]){
     try{if(fr!=null)fr.close();}catch(Exception ignored){}
     try{if(ffd!=null)ffd.close();}catch(Exception ignored){}
     return;}
    pfd[0]=ffd;renderer[0]=fr;pageCount[0]=fcount;
    if(fr==null)status.setText(
     "Não consegui abrir este PDF aqui. Use o leitor da Xiaomi pelo +.");
    else showPage[0].run();
   });
  });
  openFile[0].run();
  return col;
 }
}
