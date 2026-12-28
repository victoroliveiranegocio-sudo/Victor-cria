package com.victor.victorcria.novo.backup;
import android.net.Uri;import com.victor.victorcria.novo.core.Host;
import java.io.*;import java.security.SecureRandom;
import javax.crypto.*;import javax.crypto.spec.*;
/** Backup com senha (do VICTOR CRIA): AES-256-GCM + PBKDF2, senha
 *  nunca guardada. Formato: magic DVCR1 + salt16 + iv12 + cifrado. */
public class BackupCrypto{
 static final byte[] MAGIC={'D','V','C','R','1'};
 public static volatile String pendingPassword;
 static SecretKey key(String pw,byte[] salt)throws Exception{
  PBEKeySpec spec=new PBEKeySpec(pw.toCharArray(),salt,120000,256);
  return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
   .generateSecret(spec).getEncoded(),"AES");}
 public static void exportEncrypted(Host h,Uri dest,String pw)throws Exception{
  File tmp=new File(h.activity().getCacheDir(),"victor-cria-tmp-"+System.nanoTime()+".zip");
  try{BackupUtil.exportZip(h,Uri.fromFile(tmp),true);
   byte[] salt=new byte[16],iv=new byte[12];SecureRandom r=new SecureRandom();
   r.nextBytes(salt);r.nextBytes(iv);
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
   c.init(Cipher.ENCRYPT_MODE,key(pw,salt),new GCMParameterSpec(128,iv));
   OutputStream os=h.activity().getContentResolver().openOutputStream(dest);
   if(os==null)throw new IOException("Não consegui salvar");
   try{os.write(MAGIC);os.write(salt);os.write(iv);
    CipherOutputStream cos=new CipherOutputStream(os,c);
    FileInputStream in=new FileInputStream(tmp);byte[]buf=new byte[8192];int n;
    while((n=in.read(buf))>0)cos.write(buf,0,n);
    in.close();cos.close();}finally{try{os.close();}catch(Exception ignored){}}
  }finally{tmp.delete();}}
 public static String importEncrypted(Host h,Uri src,String pw)throws Exception{
  InputStream is=h.activity().getContentResolver().openInputStream(src);
  if(is==null)throw new IOException("Não consegui abrir");
  File tmp=new File(h.activity().getCacheDir(),"victor-cria-dec-"+System.nanoTime()+".zip");
  try{byte[] magic=new byte[5],salt=new byte[16],iv=new byte[12];
   if(is.read(magic)!=5||!java.util.Arrays.equals(magic,MAGIC))
    throw new IOException("Não é backup com senha do VICTOR CRIA");
   if(is.read(salt)!=16||is.read(iv)!=12)throw new IOException("Arquivo incompleto");
   Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
   c.init(Cipher.DECRYPT_MODE,key(pw,salt),new GCMParameterSpec(128,iv));
   CipherInputStream cis=new CipherInputStream(is,c);
   FileOutputStream out=new FileOutputStream(tmp);byte[]buf=new byte[8192];int n;long total=0;
   while((n=cis.read(buf))>0){total+=n;
    if(total>900L*1024*1024)throw new IOException("Backup grande demais");
    out.write(buf,0,n);}
   out.close();cis.close();
   return BackupUtil.importProprio(h,Uri.fromFile(tmp));
  }catch(Exception e){
   if(e.getMessage()!=null&&e.getMessage().contains("senha"))throw e;
   throw new IOException("Senha errada ou arquivo danificado");
  }finally{try{is.close();}catch(Exception ignored){}tmp.delete();}}
}
