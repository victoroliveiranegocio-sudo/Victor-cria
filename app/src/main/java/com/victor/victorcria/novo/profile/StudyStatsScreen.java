package com.victor.victorcria.novo.profile;
import android.content.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.text.*;import java.util.*;
/** Estatisticas de estudo (1.38), tela nova pelo + do Perfil,
 *  retorno por gesto. Le o que o app ja guarda: tempo por
 *  prancheta (boardtime:<nome> e boardtime:<nome>:<dia>, gravado
 *  pela prancheta) e lembrete de pausa. Estudando agora mora
 *  em Pranchetas desde a 1.84 (sem residuo aqui). */
public final class StudyStatsScreen{
 private StudyStatsScreen(){}
 public static void open(Host h){
  h.show(build(h),"Estatísticas de estudo",()->build(h));}
 static String fmt(long secs){
  if(secs<60)return secs+"s";
  long m=secs/60;if(m<60)return m+" min";
  return (m/60)+"h "+(m%60)+"min";}
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Estatísticas de estudo",28,true));
  String today=new SimpleDateFormat("yyyy-MM-dd",Locale.US)
   .format(new Date());
  // Ultimos 7 dias (hoje por ultimo).
  List<String> days=new ArrayList<>();
  Calendar cal=Calendar.getInstance();
  SimpleDateFormat df=new SimpleDateFormat("yyyy-MM-dd",Locale.US);
  for(int i=6;i>=0;i--){
   Calendar d=(Calendar)cal.clone();d.add(Calendar.DAY_OF_YEAR,-i);
   days.add(df.format(d.getTime()));}
  List<String> boards=st.list("boards");
  long totalAll=0,todayAll=0,weekAll=0;
  List<String[]> perBoard=new ArrayList<>();
  for(String b:boards){
   long total=st.i("boardtime:"+b,0);
   long td=st.i("boardtime:"+b+":"+today,0);
   long week=0;
   for(String day:days)week+=st.i("boardtime:"+b+":"+day,0);
   totalAll+=total;todayAll+=td;weekAll+=week;
   perBoard.add(new String[]{b,""+total,""+td,""+week});}
  col.addView(Ui.text(c,t,"Tempo de prancheta",20,true));
  col.addView(Ui.sub(c,t,"Hoje: "+fmt(todayAll)
   +" · Últimos 7 dias: "+fmt(weekAll)
   +" · Total: "+fmt(totalAll)));
  if(boards.isEmpty())
   col.addView(Ui.sub(c,t,"Nenhuma prancheta ainda — o tempo conta com a prancheta aberta."));
  perBoard.sort((a,b)->Long.compare(
   Long.parseLong(b[1]),Long.parseLong(a[1])));
  for(String[] row:perBoard){
   long total=Long.parseLong(row[1]);
   if(total<=0)continue;
   col.addView(Ui.text(c,t,row[0],17,true));
   col.addView(Ui.sub(c,t,"Hoje "+fmt(Long.parseLong(row[2]))
    +" · 7 dias "+fmt(Long.parseLong(row[3]))
    +" · Total "+fmt(total)));}
  // Por dia da semana atual.
  col.addView(Ui.text(c,t,"Últimos 7 dias",20,true));
  SimpleDateFormat labelFmt=new SimpleDateFormat("EEE d/M",new Locale("pt","BR"));
  for(String day:days){
   long secs=0;
   for(String b:boards)secs+=st.i("boardtime:"+b+":"+day,0);
   String label=day;
   try{label=labelFmt.format(df.parse(day));}catch(Exception ignored){}
   col.addView(Ui.sub(c,t,label+(day.equals(today)?" (hoje)":"")
    +": "+fmt(secs)));}
  // Pausa (Estudando agora saiu p/ Pranchetas na 1.84).
  col.addView(Ui.text(c,t,"Pausa",20,true));
  col.addView(Ui.sub(c,t,"Lembrete a cada "+st.i("breakMins",50)
   +" min de estudo (Perfil → Tempo de estudo)."));
  h.setPlusOptions(
   PlusOption.page("Perfil","◉",()->h.go("Perfil")));
  return Ui.scroll(c,col);
 }
}
