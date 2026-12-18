package app.a17.assistant;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.lang.ref.WeakReference;
import java.security.MessageDigest;
import java.util.Locale;

final class PortableModels {
 static final String PACKAGE="app.luma.buddy.fresh";
 private static final String TEXT="gemma-3-270m-it-heretic-q4_k_m.gguf";
 private static final long SIZE=253114976L;
 private static boolean installing;
 private static WeakReference<MainActivity> owner=new WeakReference<>(null);

 static boolean included(Context context){return PACKAGE.equals(context.getPackageName());}
 static boolean installing(){return installing;}

 static void prepare(MainActivity activity){
  if(!included(activity)||activity.shared)return;
  owner=new WeakReference<>(activity);
  if(installing)return;
  File directory=activity.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS);
  if(directory==null)return;
  File file=new File(directory,TEXT);
  if(file.isFile()&&file.length()==SIZE)return;
  installing=true;
  activity.status.setText("Preparing bundled chat model…");
  Context app=activity.getApplicationContext();
  new Thread(()->{
   boolean ok;
   try{
    extract(app,file,SIZE,"6748930aa4d6eb744c181331b53b698c5ddc99ce55f9904487c8b8ac54692bcd");
    ok=true;
   }catch(Exception error){ok=false;}
   final boolean installed=ok;
   new Handler(Looper.getMainLooper()).post(()->{
    installing=false;
    MainActivity main=owner.get();
    if(main==null||main.isDestroyed())return;
    if(installed)main.portableRefresh();
    else main.status.setText("Could not prepare bundled chat model. Free storage and reopen Luma.");
    Chats.refreshPanel(main);
   });
  },"Luma offline model setup").start();
 }

 static void extract(Context context,File destination,long size,String hash)throws Exception{
  if(destination.isFile()&&destination.length()==size)return;
  File folder=destination.getParentFile();
  if(folder==null||(!folder.isDirectory()&&!folder.mkdirs()))throw new IOException("Model folder unavailable");
  if(folder.getUsableSpace()<size+64L*1024*1024)throw new IOException("Not enough free space");
  File temporary=File.createTempFile("model-",".partial",folder);
  try{
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   long total=0;
   try(InputStream in=context.getAssets().open("offline-models/"+destination.getName());
       FileOutputStream out=new FileOutputStream(temporary)){
    byte[] data=new byte[131072];
    int count;
    while((count=in.read(data))!=-1){
     total+=count;
     if(total>size)throw new IOException("Model exceeds its expected size");
     digest.update(data,0,count);
     out.write(data,0,count);
    }
    out.getFD().sync();
   }
   StringBuilder hex=new StringBuilder();
   for(byte b:digest.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
   if(total!=size||!hash.contentEquals(hex))throw new IOException("Model integrity check failed");
   if(!temporary.renameTo(destination))throw new IOException("Could not install bundled model");
  }finally{temporary.delete();}
 }
}
