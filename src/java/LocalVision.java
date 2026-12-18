package app.a17.assistant;

import android.content.Context;
import android.os.SystemClock;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;
import org.json.*;

final class LocalVision {
 private static final String SOURCE="https://huggingface.co/mradermacher/Qwen3-VL-2B-Instruct-abliterated-v1-GGUF/resolve/444bcbd517d22e440f10693c4363e833e5ff292c/";
 private static final String PREFIX="Qwen3-VL-2B-Instruct-abliterated-v1";
 private static final String[] NAMES={PREFIX+".Q3_K_M.gguf",PREFIX+".mmproj-Q8_0.gguf"};
 private static final long[] SIZES={939540448L,445053632L};
 private static final String[] HASHES={
  "6480a64d5bd1764c454a60f408a998c7945f6e44c4a0bf9f4dbe72b21cf89ef9",
  "4ce7b5fbf392e00b34d19243506a3d1a65e0cabb4dd475810eacc6845dee6fc4"
 };
 static volatile boolean downloading;
 static volatile String downloadStatus="";
 private static Process process;
 private static int port;
 private static String token;
 private static final Object LIFECYCLE=new Object();
 private static int session;
 private static final android.os.Handler IDLE=new android.os.Handler(android.os.Looper.getMainLooper());
 private static final Runnable SHUTDOWN=LocalVision::release;

 static File folder(Context context){return new File(context.getNoBackupFilesDir(),"luma-vision");}
 static boolean ready(Context context){
  File dir=folder(context);
  for(int i=0;i<NAMES.length;i++)if(new File(dir,NAMES[i]).length()!=SIZES[i])return false;
  return true;
 }
 static synchronized void download(Context context){
  if(downloading||ready(context))return;
  Context app=context.getApplicationContext();
  downloading=true;
  boolean bundled=PortableModels.included(app);
  downloadStatus=bundled?"Preparing bundled vision model":"Preparing model download";
  new Thread(()->{
   try{
    File dir=folder(app);
    if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Model folder unavailable");
    long remaining=0;
    for(int i=0;i<NAMES.length;i++)if(new File(dir,NAMES[i]).length()!=SIZES[i])remaining+=SIZES[i];
    if(dir.getUsableSpace()<remaining+150000000L)throw new IOException("Free at least 1.5 GB for the vision model.");
    for(int i=0;i<NAMES.length;i++){
     if(bundled){
      downloadStatus="Installing bundled vision · part "+(i+1)+" of 2";
      PortableModels.extract(app,new File(dir,NAMES[i]),SIZES[i],HASHES[i]);
     }else downloadFile(dir,i);
    }
    downloadStatus="Local vision model ready";
   }catch(Exception e){downloadStatus=bundled?"Could not prepare bundled vision. Check free storage, then retry.":"Download incomplete. Check storage and internet, then tap Download again.";}
   finally{downloading=false;}
  },"Luma vision weights").start();
 }
 private static void downloadFile(File dir,int index)throws Exception{
  File finalFile=new File(dir,NAMES[index]);
  if(finalFile.length()==SIZES[index])return;
  File partial=new File(dir,NAMES[index]+".partial");
  HttpsURLConnectionFactory connection=new HttpsURLConnectionFactory(SOURCE+NAMES[index]);
  try{
   HttpURLConnection request=connection.http;
   if(request.getResponseCode()!=200)throw new IOException();
   MessageDigest digest=MessageDigest.getInstance("SHA-256");
   long count=0,next=0;
   try(InputStream input=request.getInputStream();OutputStream output=new FileOutputStream(partial)){
    byte[] buffer=new byte[131072];
    for(int n;(n=input.read(buffer))!=-1;){
     count+=n;
     if(count>SIZES[index])throw new IOException();
     digest.update(buffer,0,n);
     output.write(buffer,0,n);
     if(count>=next){
      downloadStatus=String.format(Locale.US,"Downloading part %d of 2 · %d%%",index+1,100*count/SIZES[index]);
      next=count+2000000;
     }
    }
   }
   StringBuilder hex=new StringBuilder();
   for(byte b:digest.digest())hex.append(String.format(Locale.US,"%02x",b&255));
   if(count!=SIZES[index]||!HASHES[index].contentEquals(hex))throw new IOException("Verification failed");
   if(!partial.renameTo(finalFile))throw new IOException();
  }finally{connection.http.disconnect();partial.delete();}
 }
 private static final class HttpsURLConnectionFactory {
  final HttpURLConnection http;
  HttpsURLConnectionFactory(String url)throws IOException{
   http=(javax.net.ssl.HttpsURLConnection)new URL(url).openConnection();
   http.setConnectTimeout(15000);
   http.setReadTimeout(45000);
  }
 }

 static void release(){
  IDLE.removeCallbacks(SHUTDOWN);
  synchronized(LIFECYCLE){
   session++;
   if(process!=null){process.destroy();process=null;}
  }
 }
 private static void ensureStarted(Context context,int ticket)throws Exception{
  synchronized(LIFECYCLE){
   if(ticket!=session)throw new InterruptedIOException();
   if(process!=null&&process.isAlive())return;
  }
  OnDevice text=MainActivity.engine;
  if(text!=null)text.close();
  synchronized(LIFECYCLE){
   if(ticket!=session)throw new InterruptedIOException();
   try(ServerSocket reserve=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=reserve.getLocalPort();}
   token=UUID.randomUUID().toString();
   File dir=folder(context);
   String libs=context.getApplicationInfo().nativeLibraryDir;
   ProcessBuilder builder=new ProcessBuilder(new File(libs,"liba17_runtime.so").getAbsolutePath(),
      "--model",new File(dir,NAMES[0]).getAbsolutePath(),"--mmproj",new File(dir,NAMES[1]).getAbsolutePath(),
      "--host","127.0.0.1","--port",Integer.toString(port),"--api-key",token,
      "--ctx-size","2304","--parallel","1","--threads","3","--image-max-tokens","512",
      "--offline","--no-webui","--no-warmup","--jinja");
   builder.environment().put("LD_LIBRARY_PATH",libs);
   builder.redirectErrorStream(true);
   process=builder.start();
   Process child=process;
   Thread drain=new Thread(()->{
    try(InputStream stream=child.getInputStream()){byte[] buf=new byte[8192];while(stream.read(buf)!=-1){}}
    catch(IOException ignored){}
   },"Luma vision runtime");
   drain.setDaemon(true);
   drain.start();
  }
  long until=SystemClock.elapsedRealtime()+65000;
  while(SystemClock.elapsedRealtime()<until){
   synchronized(LIFECYCLE){
    if(ticket!=session||process==null||!process.isAlive())throw new IOException();
   }
   try { request("/health",null,1500);return; }
   catch(IOException wait){Thread.sleep(450);}
  }
  throw new IOException("Local runtime startup timed out");
 }
 static String infer(Context context,String image,String question)throws Exception{
  if(!ready(context))return "Download the local vision model first.";
  IDLE.removeCallbacks(SHUTDOWN);
  int ticket;
  synchronized(LIFECYCLE){ticket=session;}
  try{
   ensureStarted(context,ticket);
   JSONArray content=new JSONArray()
     .put(new JSONObject().put("type","image_url").put("image_url",new JSONObject().put("url",image)))
     .put(new JSONObject().put("type","text").put("text",question));
   JSONObject request=new JSONObject().put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",content)))
     .put("max_tokens",180).put("temperature",0.2).put("stream",false);
   JSONObject response=request("/v1/chat/completions",request,85000);
   String answer=response.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content").trim();
   return answer.isEmpty()?"The local model returned no description.":answer;
  }catch(Exception e){
   release();
   throw e;
  }finally{
   synchronized(LIFECYCLE){if(ticket==session)IDLE.postDelayed(SHUTDOWN,90000);}
  }
 }
 private static JSONObject request(String path,JSONObject body,int timeout)throws Exception{
  HttpURLConnection http=(HttpURLConnection)new URL("http://127.0.0.1:"+port+path).openConnection(Proxy.NO_PROXY);
  http.setInstanceFollowRedirects(false);
  http.setConnectTimeout(1500);
  http.setReadTimeout(timeout);
  http.setRequestProperty("Authorization","Bearer "+token);
  try{
   if(body!=null){
    byte[] bytes=body.toString().getBytes("UTF-8");
    http.setRequestMethod("POST");
    http.setDoOutput(true);
    http.setRequestProperty("Content-Type","application/json");
    http.setFixedLengthStreamingMode(bytes.length);
    try(OutputStream out=http.getOutputStream()){out.write(bytes);}
   }
   try(InputStream in=http.getInputStream()){
    ByteArrayOutputStream result=new ByteArrayOutputStream();
    byte[] buf=new byte[4096];
    for(int n;(n=in.read(buf))!=-1;){
     if(result.size()+n>200000)throw new IOException();
     result.write(buf,0,n);
    }
    return new JSONObject(result.toString("UTF-8"));
   }
  }finally{http.disconnect();}
 }
}
