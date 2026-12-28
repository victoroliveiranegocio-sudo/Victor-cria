package com.victor.victorcria.novo.core;
import android.view.View;import java.util.*;import java.util.function.*;
/** Pilha deterministica de telas retidas: cada entrada guarda a View viva
 *  (estado/rolagem), o + e o voltar da propria tela e a fabrica para
 *  reconstruir no lugar apos mudanca de tema/dados, sem sair da tela. */
public class Nav{
 public static class Entry{
  public final String key,title;public View view;
  public Supplier<View> factory;public List<PlusOption> plusOptions;
  public BooleanSupplier back;public int themeGen;
  public final java.util.Map<String,Long> gens=new java.util.HashMap<>();
  public Entry(String k,String t,View v,Supplier<View> f){key=k;title=t;view=v;factory=f;}
 }
 public final List<Entry> stack=new ArrayList<>();
 public Entry top(){return stack.isEmpty()?null:stack.get(stack.size()-1);}
 public Entry find(String key){for(int i=stack.size()-1;i>=0;i--)
  if(stack.get(i).key.equals(key))return stack.get(i);return null;}
 public void push(Entry e){stack.add(e);
  // Teto da pilha: tela retida guarda view/bitmap; acima de 24 as
  // mais antigas (nunca a raiz nem a atual) saem e liberam memoria.
  while(stack.size()>24)stack.remove(1);}
 /** Volta ate a entrada da chave, descartando so o que esta acima dela. */
 public Entry popTo(String key){Entry e=find(key);if(e==null)return null;
  while(top()!=e)stack.remove(stack.size()-1);return e;}
 public Entry pop(){if(stack.size()<=1)return null;
  stack.remove(stack.size()-1);return top();}
 public String path(){StringBuilder s=new StringBuilder();
  for(Entry e:stack){if(s.length()>0)s.append(" > ");s.append(e.title);}return s.toString();}
}
