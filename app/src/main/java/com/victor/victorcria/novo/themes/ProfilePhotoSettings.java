package com.victor.victorcria.novo.themes;
import android.content.*;import android.graphics.*;import android.view.*;import android.widget.*;
import com.victor.victorcria.novo.core.*;import java.util.*;
/** Temas > Foto de perfil (1.70): formato (quadrada arredondada,
 *  circulo, oval, squircle), tamanho e borda nenhuma ou na cor
 *  da roda com espessura — valendo na inicial E no perfil, com
 *  sombra difusa de 50% nas cores do fundo/tema. Previa com a
 *  foto real; aplicar reconstrói no lugar (permanencia). */
public class ProfilePhotoSettings{
 public static View build(Host h){
  Context c=h.activity();Theme t=h.theme();Store st=h.store();
  LinearLayout col=Ui.col(c);
  col.addView(Ui.text(c,t,"Foto de perfil",28,true));
  col.addView(Ui.sub(c,t,"Formato, tamanho e borda valem na tela inicial e no perfil. Sombra difusa nas cores do fundo/tema. Arraste da borda para voltar."));
  // Previa real, no tamanho escolhido.
  ProfilePhotoView preview=new ProfilePhotoView(c);preview.configure(t);
  // 1.82: previa hi-res, mesmo pedido da Inicial/Perfil.
  ImageLoader.loadHiResFor(preview,st.s("profile",""),
   ImageLoader.PROFILE_MAX,bmp->preview.post(()->
   preview.setImageBitmap(bmp)));
  int ph=Math.round(300*t.profileSize/100f);
  int pw=ProfilePhotoView.widthFor(t.profileShape,ph);
  LinearLayout prow=Ui.row(c);prow.setGravity(Gravity.CENTER);
  prow.addView(preview,new LinearLayout.LayoutParams(pw,ph));
  col.addView(prow);
  col.addView(Ui.text(c,t,"Formato",19,true));
  List<View> shapes=new ArrayList<>();
  String[] glyphs={"▣","◉","⬭","▢"};
  for(int i=0;i<ProfilePhotoView.SHAPES.length;i++){
   final String key=ProfilePhotoView.SHAPES[i];
   final String label=ProfilePhotoView.SHAPE_LABELS[i];
   shapes.add(Icons.tile(c,t,glyphs[i],
    (key.equals(t.profileShape)?"✓ ":"")+label,i,
    v->{st.putS("profileShape",key);h.toast("Foto: "+label);h.rebuild();}));}
  Ui.grid(c,col,shapes,2);
  slider(h,col,"Tamanho da foto",t.profileSize,70,140,"%","profileSize");
  col.addView(Ui.text(c,t,"Borda",19,true));
  col.addView(Ui.sub(c,t,t.profileBorderHue<0||t.profileBorderWidth<=0
   ?"Sem borda. Arraste a cor da roda para ligar."
   :"Borda na cor da roda, espessura "+t.profileBorderWidth+"."));
  LinearLayout brow=Ui.row(c);
  brow.addView(Ui.pill(c,t,"Sem borda",v->{
   st.putI("profileBorderHue",-1);st.putI("profileBorderWidth",0);
   h.toast("Foto sem borda");h.rebuild();},0,
   t.profileBorderHue<0||t.profileBorderWidth<=0));
  col.addView(brow);
  // Cor da roda: matiz 0-359, com amostra viva ao lado.
  final TextView hueLabel=Ui.text(c,t,"Cor da borda (roda de cores)",17,true);
  col.addView(hueLabel);
  final View hueSample=new View(c);
  hueSample.setBackgroundColor(t.profileBorderHue<0
   ?Color.TRANSPARENT:Color.HSVToColor(
     new float[]{t.profileBorderHue,.78f,.92f}));
  col.addView(hueSample,new LinearLayout.LayoutParams(-1,56));
  SeekBar hue=Ui.seek(c,t);hue.setMax(359);
  hue.setProgress(Math.max(0,t.profileBorderHue));
  hue.setContentDescription("Cor da borda na roda de cores");
  hue.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    if(!u)return;
    hueSample.setBackgroundColor(Color.HSVToColor(
     new float[]{p,.78f,.92f}));}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){
    st.putI("profileBorderHue",s.getProgress());
    if(st.i("profileBorderWidth",0)<=0)st.putI("profileBorderWidth",8);
    h.rebuild();}});
  col.addView(hue);
  slider(h,col,"Espessura da borda",t.profileBorderWidth,0,28,"","profileBorderWidth");
  PinterestMenu.section(c,t,col,"Foto",Arrays.asList(
   Icons.menuTile(c,t,"◉","Trocar foto",0,v->h.pickImage(32)),
   Icons.menuTile(c,t,"◉","Abrir Perfil",1,v->h.go("Perfil")),
   Icons.menuTile(c,t,"⌂","Ver na inicial",2,v->h.go("Início"))));
  h.setPlusOptions(
   new PlusOption("Trocar foto","◉",()->h.pickImage(32)),
   PlusOption.page("Perfil","◉",()->h.go("Perfil")),
   PlusOption.page("Temas","✎",()->h.go("Temas")));
  return Ui.scroll(c,col);
 }
 static void slider(Host h,LinearLayout col,String label,int value,
   int min,int max,String suffix,String key){
  Context c=h.activity();Theme t=h.theme();
  TextView tv=Ui.text(c,t,label+": "+value+suffix,17,true);col.addView(tv);
  SeekBar sb=Ui.seek(c,t);sb.setMax(max-min);
  sb.setProgress(Math.max(min,Math.min(max,value))-min);
  sb.setContentDescription(label);
  sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int p,boolean u){
    if(u)tv.setText(label+": "+(p+min)+suffix);}
   public void onStartTrackingTouch(SeekBar s){}
   public void onStopTrackingTouch(SeekBar s){
    h.store().putI(key,s.getProgress()+min);h.rebuild();}});
  col.addView(sb);
  col.addView(Ui.sub(c,t,"Esquerda: menor • Direita: maior"));
 }
}
