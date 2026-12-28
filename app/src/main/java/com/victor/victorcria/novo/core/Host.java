
package com.victor.victorcria.novo.core;
/** Contrato entre MainActivity e as telas: navegação, seletores, + e voltar. */
import android.view.View;
public interface Host{
 Store store(); Theme theme(); void show(View v,String title);
 void show(View v,String title,java.util.function.Supplier<View> factory); void go(String name); void back(); void rebuild();
 void openImagePalette(String path);
 void pickImage(int code); void pickImages(int code); void pickTree(int code); void pickFolderTree(int code,String initial); void pickFile(int code,String mime); void pickFiles(int code,String mime);
 void createDoc(int code,String name); void toast(String s); void previewBackground(int sharpness);
 void setPlus(String label,Runnable r); void setPlusOptions(PlusOption... options);
 boolean updatePlusForView(View v,java.util.List<PlusOption> options);
 void setBackInterceptor(java.util.function.BooleanSupplier b); void showNoFade(View v,String title);
 /** Sai da pagina v (e do que estiver acima dela) SEM passar pelo
  *  interceptador de voltar dela: "retornar ao app" de um site nao
  *  pode andar no historico do site (Instagram/Google Imagens
  *  retrocediam paginas em vez de sair). A pagina retida (WebView)
  *  nao e destruida: reabrir volta ao mesmo ponto. */
 void leavePage(View v);
 android.app.Activity activity();
}
