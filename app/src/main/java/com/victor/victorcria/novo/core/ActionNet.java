package com.victor.victorcria.novo.core;
import android.app.ActivityManager;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.view.Choreographer;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
/**
 * Rede de acao do VICTOR CRIA: o ponto unico onde as funcoes se falam.
 *
 * Antes cada pagina tinha seu pool de threads, seus handlers, seus caches
 * e chamava rebuild()/toast() direto: trabalho duplicado, decode repetido,
 * telas retidas segurando bitmap, animacao rodando escondida e um erro
 * numa funcao derrubando o caminho inteiro. Aqui tudo passa por quatro
 * trilhos coordenados:
 *
 * 1) EVENTOS (publish/subscribe): dados/tema/navegacao/memoria/bateria
 *    avisam quem ouve, coalescidos por topico+chave (rajada vira um aviso),
 *    sempre na UI, com cada ouvinte isolado em try/catch — um ouvinte que
 *    quebra nao derruba os outros nem quem publicou. Assinatura tem dono
 *    (scope) e morre com ele: tela que sai nao recebe nem segura nada.
 * 2) TRABALHO (lanes): tres filas compartilhadas e limitadas no lugar de
 *    ~15 pools/threads soltas. interactive = resposta ao toque, io =
 *    disco/rede/decode leve, heavy = backup/zip/decode grande (1 por vez).
 *    Dedupe por chave (mesmo trabalho pedido 10x roda 1x), cancelamento
 *    por chave/escopo e fila com teto: sob pressao, prefetch e descartado
 *    em vez de acumular ate travar/estourar memoria.
 * 3) GOVERNADOR (memoria/bateria): le classe de memoria, low-RAM, economia
 *    de bateria, estado termico e primeiro/segundo plano; define orcamento
 *    de cache, se pode prefetch/animar e poda os caches registrados nos
 *    avisos de trim do sistema. Em segundo plano: sem animacao, sem
 *    prefetch, sem polling — so trabalho que o usuario pediu termina.
 * 4) RENDERIZACAO: invalidate coalescido por quadro (vsync) e publicacao
 *    de UI agrupada: varias funcoes pedindo redesenho no mesmo quadro
 *    geram um desenho so, fluido e sem gastar bateria a toa.
 *
 * Regras de uso: funcao nova publica o que mudou e ouve o que lhe importa;
 * trabalho de fundo entra numa lane com chave; cache novo se registra p/
 * poda; nada de new Thread/pool proprio (trava anti-retorno confere).
 */
public final class ActionNet{
 private ActionNet(){}
 // ---- topicos da rede (contrato entre funcoes) ----
 public static final String T_NAV="nav";            // pagina atual mudou
 public static final String T_THEME="theme";        // tema/fonte/fundo/tamanhos
 public static final String T_DATA="data";          // pastas/imagens/pranchetas/sites/livros
 public static final String T_PROFILE="profile";    // nome/foco/capa/foto/objetivo
 public static final String T_STUDY="study";        // estudando agora/tempo/estatisticas
 public static final String T_COLORS="colors";      // paleta/material/mescla
 public static final String T_BACKUP="backup";      // exportou/importou/mesclou
 public static final String T_MEMORY="memory";      // trim/low memory
 public static final String T_POWER="power";        // bateria/termico/plano
 public static final String T_ERROR="error";        // erro contido numa funcao
 public interface Listener{void onEvent(Event e);}
 public interface Trimmer{void trim(int level);}
 public static final class Event{
  public final String topic,key,detail;public final long at;
  Event(String t,String k,String d){topic=t;key=k==null?"":k;detail=d==null?"":d;
   at=System.currentTimeMillis();}
  public String toString(){return topic+"/"+key+" "+detail;}
 }
 /** Assinatura com dono: fechar (ou o dono sumir) cancela a escuta. */
 public static final class Sub implements AutoCloseable{
  final String topic;final WeakReference<Object> scope;
  final Listener listener;volatile boolean closed;
  Sub(String t,Object s,Listener l){topic=t;scope=new WeakReference<>(s);
   listener=l;}
  public void close(){closed=true;subs.remove(this);}
  boolean alive(){return !closed&&scope.get()!=null;}
 }
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final CopyOnWriteArrayList<Sub> subs=new CopyOnWriteArrayList<>();
 private static final Map<String,Event> pending=new ConcurrentHashMap<>();
 private static final AtomicBoolean flushQueued=new AtomicBoolean();
 private static final AtomicLong published=new AtomicLong(),delivered=new AtomicLong(),
  contained=new AtomicLong(),deduped=new AtomicLong(),dropped=new AtomicLong();
 /** Ouve um topico enquanto o dono (tela/objeto) viver. */
 public static Sub subscribe(String topic,Object scope,Listener l){
  if(topic==null||scope==null||l==null)return null;
  Sub s=new Sub(topic,scope,l);subs.add(s);return s;}
 public static void unsubscribeScope(Object scope){
  if(scope==null)return;
  for(Sub s:subs)if(s.scope.get()==scope)s.close();}
 /** Publica sem bloquear: coalesce rajadas do mesmo topico+chave e
  *  entrega na UI no proximo ciclo curto (16ms), um aviso so. */
 public static void publish(String topic,String key,String detail){
  if(topic==null)return;
  pending.put(topic+"\n"+(key==null?"":key),new Event(topic,key,detail));
  published.incrementAndGet();
  if(flushQueued.compareAndSet(false,true))
   MAIN.postDelayed(ActionNet::flushEvents,16);}
 public static void publish(String topic,String key){publish(topic,key,"");}
 // Geracao sincrona por topico: quem grava marca na hora; tela retida
 // compara ao voltar e se reconstroi se ficou velha, sem depender do
 // aviso assincrono chegar antes da navegacao.
 private static final Map<String,AtomicLong> generations=new ConcurrentHashMap<>();
 public static long bump(String topic){
  long g=generations.computeIfAbsent(topic,k->new AtomicLong()).incrementAndGet();
  publish(topic,"gen",""+g);return g;}
 public static long generation(String topic){
  AtomicLong g=generations.get(topic);return g==null?0:g.get();}
 private static void flushEvents(){
  flushQueued.set(false);
  if(pending.isEmpty())return;
  List<Event> batch=new ArrayList<>(pending.values());pending.clear();
  // ordem estavel: tema/dados antes de navegacao evita redesenho duplo
  batch.sort(Comparator.comparingInt(e->rank(e.topic)));
  for(Event e:batch)deliver(e);
  if(!pending.isEmpty()&&flushQueued.compareAndSet(false,true))
   MAIN.postDelayed(ActionNet::flushEvents,16);}
 private static int rank(String t){
  if(T_MEMORY.equals(t)||T_POWER.equals(t))return 0;
  if(T_THEME.equals(t))return 1;
  if(T_DATA.equals(t)||T_PROFILE.equals(t)||T_COLORS.equals(t))return 2;
  if(T_BACKUP.equals(t)||T_STUDY.equals(t))return 3;
  if(T_NAV.equals(t))return 4;return 5;}
 private static void deliver(Event e){
  for(Sub s:subs){
   if(!s.topic.equals(e.topic)&&!"*".equals(s.topic))continue;
   if(!s.alive()){s.close();continue;}
   try{s.listener.onEvent(e);delivered.incrementAndGet();}
   catch(Throwable t){contained.incrementAndGet();
    if(!T_ERROR.equals(e.topic))
     publish(T_ERROR,e.topic,String.valueOf(t));}}}
 // ---- trabalho: lanes compartilhadas, limitadas e com dedupe ----
 public enum Lane{INTERACTIVE,IO,HEAVY}
 private static ThreadFactory factory(String name){
  AtomicInteger n=new AtomicInteger();
  return r->{Thread t=new Thread(r,"victorcria-"+name+"-"+n.incrementAndGet());
   t.setDaemon(true);t.setPriority(name.equals("heavy")?Thread.MIN_PRIORITY+1
    :Thread.NORM_PRIORITY-1);return t;};}
 private static ThreadPoolExecutor lane(String name,int core,int max,int queue){
  ThreadPoolExecutor e=new ThreadPoolExecutor(core,max,30,TimeUnit.SECONDS,
   new ArrayBlockingQueue<>(queue),factory(name),
   (r,ex)->dropped.incrementAndGet()); // fila cheia: descarta, nao trava
  e.allowCoreThreadTimeOut(true);return e;}
 // Total maximo 6 threads de fundo p/ o app inteiro (antes ~35 somando
 // pools): menos memoria de pilha, menos troca de contexto, mesma fluidez.
 private static final ThreadPoolExecutor INTERACTIVE=lane("ui-work",2,2,128);
 private static final ThreadPoolExecutor IO=lane("io",3,3,256);
 private static final ThreadPoolExecutor HEAVY=lane("heavy",1,1,32);
 public static ExecutorService executor(Lane l){
  return l==Lane.HEAVY?HEAVY:l==Lane.INTERACTIVE?INTERACTIVE:IO;}
 private static final Map<String,Future<?>> inflight=new ConcurrentHashMap<>();
 /** Roda trabalho de fundo com dedupe: mesma chave ja em andamento nao
  *  roda de novo (miniatura/decode/download repetido vira um so). */
 public static Future<?> work(Lane lane,String key,Runnable job){
  if(job==null)return null;
  if(key==null||key.isEmpty())return submit(lane,job);
  Future<?> old=inflight.get(key);
  if(old!=null&&!old.isDone()){deduped.incrementAndGet();return old;}
  final String k=key;
  // Reserva a chave ANTES de submeter: dois chamadores nao rodam o
  // mesmo trabalho, e rejeicao libera a chave (nunca trava p/ sempre).
  CompletableFuture<Void> slot=new CompletableFuture<>();
  Future<?> prev=inflight.putIfAbsent(k,slot);
  if(prev!=null&&!prev.isDone()){deduped.incrementAndGet();return prev;}
  Future<?> f=submit(lane,()->{try{job.run();slot.complete(null);}
   catch(Throwable t){contained.incrementAndGet();slot.complete(null);
    publish(T_ERROR,k,String.valueOf(t));}
   finally{inflight.remove(k,slot);}});
  if(f==null){inflight.remove(k,slot);slot.complete(null);
   // Fila cheia: trabalho visivel/essencial tenta de novo em seguida
   // em vez de sumir (miniatura em branco p/ sempre era o risco).
   if(k.startsWith("thumb:")||k.startsWith("backup:")
    ||k.startsWith("download:")||k.startsWith("pick:"))
    uiDelayed(null,350,()->work(lane,k,job));
   return slot;}
  return slot;}
 private static Future<?> submit(Lane lane,Runnable job){
  try{return executor(lane).submit(job);}
  catch(RejectedExecutionException e){dropped.incrementAndGet();return null;}}
 public static boolean cancelWork(String key){
  Future<?> f=key==null?null:inflight.remove(key);
  return f!=null&&f.cancel(false);}
 public static boolean busy(String key){
  Future<?> f=key==null?null:inflight.get(key);return f!=null&&!f.isDone();}
 /** Atalhos legiveis p/ substituir new Thread/pool proprio. */
 public static Future<?> io(String key,Runnable j){return work(Lane.IO,key,j);}
 public static Future<?> heavy(String key,Runnable j){return work(Lane.HEAVY,key,j);}
 public static Future<?> interactive(String key,Runnable j){
  return work(Lane.INTERACTIVE,key,j);}
 /** Volta p/ UI com guarda: se a tela morreu, nao executa nem vaza. */
 public static void ui(Object scope,Runnable r){
  if(r==null)return;
  WeakReference<Object> ref=new WeakReference<>(scope);
  MAIN.post(()->{if(scope==null||ref.get()!=null){
   try{r.run();}catch(Throwable t){contained.incrementAndGet();
    publish(T_ERROR,"ui",String.valueOf(t));}}});}
 public static void uiDelayed(Object scope,long ms,Runnable r){
  if(r==null)return;WeakReference<Object> ref=new WeakReference<>(scope);
  MAIN.postDelayed(()->{if(scope==null||ref.get()!=null){
   try{r.run();}catch(Throwable t){contained.incrementAndGet();}}},
   Math.max(0,ms));}
 /** Executa contido: erro de uma funcao vira evento, nunca crash. */
 public static void guard(String where,Runnable r){
  try{if(r!=null)r.run();}
  catch(Throwable t){contained.incrementAndGet();
   publish(T_ERROR,where,String.valueOf(t));}}
 // ---- renderizacao coalescida por quadro ----
 private static final Set<View> dirtyViews=
  Collections.newSetFromMap(new WeakHashMap<>());
 private static final AtomicBoolean frameQueued=new AtomicBoolean();
 /** Varios pedidos de redesenho no mesmo quadro = um invalidate so. */
 public static void invalidate(View v){
  if(v==null)return;
  synchronized(dirtyViews){dirtyViews.add(v);}
  if(frameQueued.compareAndSet(false,true))
   Choreographer.getInstance().postFrameCallback(t->{
    frameQueued.set(false);List<View> vs;
    synchronized(dirtyViews){vs=new ArrayList<>(dirtyViews);dirtyViews.clear();}
    for(View x:vs)if(x.isShown())x.invalidate();});}
 // ---- governador: memoria, bateria, termico, plano ----
 private static volatile boolean foreground=true,powerSave=false,lowRam=false;
 private static volatile int memoryClassMb=256,thermal=0,trimLevel=0;
 private static volatile Context appCtx;
 private static final Map<String,Trimmer> trimmers=new ConcurrentHashMap<>();
 /** Cache novo se registra aqui p/ ser podado junto, na ordem certa. */
 public static void registerCache(String name,Trimmer t){
  if(name!=null&&t!=null)trimmers.put(name,t);}
 public static synchronized void init(Context c){
  if(c==null||appCtx!=null)return;appCtx=c.getApplicationContext();
  DeviceProfile.init(appCtx); // perfil do aparelho (POCO M6 Pro 4G)
  int[] lanes=DeviceProfile.laneSizes(); // trabalho pelos nucleos reais
  INTERACTIVE.setCorePoolSize(lanes[0]);INTERACTIVE.setMaximumPoolSize(lanes[0]);
  IO.setCorePoolSize(lanes[1]);IO.setMaximumPoolSize(lanes[1]);
  HEAVY.setCorePoolSize(lanes[2]);HEAVY.setMaximumPoolSize(lanes[2]);
  try{ActivityManager am=(ActivityManager)appCtx.getSystemService(Context.ACTIVITY_SERVICE);
   if(am!=null){memoryClassMb=Math.max(64,am.getMemoryClass());
    lowRam=am.isLowRamDevice();}}catch(Exception ignored){}
  refreshPower();
  appCtx.registerComponentCallbacks(new ComponentCallbacks2(){
   public void onTrimMemory(int level){onTrim(level);}
   public void onLowMemory(){onTrim(ComponentCallbacks2.TRIM_MEMORY_COMPLETE);}
   public void onConfigurationChanged(Configuration cfg){}});
 }
 public static void setForeground(boolean fg){
  if(foreground==fg)return;foreground=fg;refreshPower(true);
  if(fg)trimLevel=0; // pressao antiga nao bloqueia prefetch p/ sempre
  publish(T_POWER,fg?"foreground":"background","");
  if(!fg){ // segundo plano: nada animando/prefetch/polling escondido
   pending.keySet().removeIf(k->k.startsWith(T_NAV));}}
 public static boolean foreground(){return foreground;}
 public static boolean powerSave(){refreshPower(false);return powerSave;}
 private static volatile long lastPowerCheck=0;
 private static void refreshPower(){refreshPower(false);}
 private static void refreshPower(boolean force){
  long now=System.currentTimeMillis();
  if(!force&&now-lastPowerCheck<5000)return; // sem IPC por quadro
  lastPowerCheck=now;
  Context c=appCtx;if(c==null)return;
  try{PowerManager pm=(PowerManager)c.getSystemService(Context.POWER_SERVICE);
   if(pm!=null){powerSave=pm.isPowerSaveMode();
    if(Build.VERSION.SDK_INT>=29)thermal=pm.getCurrentThermalStatus();}}
  catch(Exception ignored){}}
 /** Orcamento total de bitmaps em cache, pela memoria real do aparelho. */
 public static long bitmapBudgetBytes(){
  long base=(long)memoryClassMb*1024*1024;
  return DeviceProfile.bitmapBudget(base,powerSave,thermal,
   trimLevel>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW);}
 /** Prefetch so com folga: primeiro plano, sem economia/termico/trim. */
 public static boolean canPrefetch(){
  refreshPower();
  refreshPower(false);
  return foreground&&!powerSave&&thermal<3
   &&trimLevel<ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW;}
 /** Animacao decorativa (ondas) so visivel e com folga. */
 public static boolean canAnimate(){
  refreshPower(false);return foreground&&thermal<4;}
 public static int thumbMax(int wanted){
  return DeviceProfile.thumbCap(wanted,lowRam||powerSave()
   ||trimLevel>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW);}
 public static void onTrim(int level){
  trimLevel=level;
  if(level>=ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
   ||level>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW){
   for(Map.Entry<String,Trimmer> e:trimmers.entrySet())
    try{e.getValue().trim(level);}catch(Throwable t){contained.incrementAndGet();}}
  if(level>=ComponentCallbacks2.TRIM_MEMORY_COMPLETE){
   // pressao maxima: cancela prefetch/decode nao essencial em andamento
   for(String k:new ArrayList<>(inflight.keySet()))
    if(k.startsWith("thumb:")||k.startsWith("prefetch:")||k.startsWith("fav:"))
     cancelWork(k);}
  publish(T_MEMORY,"trim",""+level);
  if(level<ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)trimLevel=0;}
 /** Diagnostico p/ Ajuda/estatisticas: rede viva, sem custo quando parada. */
 public static String stats(){
  return "eventos "+published.get()+"/"+delivered.get()
   +" · dedupe "+deduped.get()+" · descartados "+dropped.get()
   +" · erros contidos "+contained.get()
   +" · ouvintes "+subs.size()+" · trabalhos "+inflight.size()
   +" · cache "+(bitmapBudgetBytes()/1048576)+"MB"
   +(lowRam?" · low-RAM":"")+(powerSave?" · economia":"")
   +" · "+DeviceProfile.summary();}
}
