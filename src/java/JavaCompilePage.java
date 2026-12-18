package app.a17.assistant;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Iterator;
import java.util.concurrent.Future;
import org.json.JSONObject;

public final class JavaCompilePage extends Activity {
 private static final int EXPORT=826;
 private static final String API="luma-java-api34-v2.jar";
 private Map<String,String> sources;
 private String project;
 private TextView status,report;
 private Button compile,build,stop,save,copy;
 private byte[] artifact;
 private boolean apkArtifact;
 private Future<?> work;
 private volatile boolean cancelled;
 private int revision;

 static void open(MainActivity owner,String project,JSONObject files)throws Exception{
  JSONObject snapshot=new JSONObject();
  Iterator<String> paths=files.keys();
  int total=0;
  while(paths.hasNext()){
   String path=paths.next();
   if(!path.toLowerCase(java.util.Locale.ROOT).endsWith(".java"))continue;
   String code=files.getString(path);
   total+=code.length();
   if(snapshot.length()>=LumaJavaCompiler.MAX_FILES||total>LumaJavaCompiler.MAX_SOURCE_CHARS){
    Chats.toast(owner,"The local compiler accepts up to 48 Java files and 220,000 source characters");
    return;
   }
   snapshot.put(path,code);
  }
  if(snapshot.length()==0){Chats.toast(owner,"Add a Java file to compile this project");return;}
  // JSON escaping can inflate the parcel even when the source count is modest.
  String input=snapshot.toString();
  if(input.length()>300000){Chats.toast(owner,"Choose a smaller Java project");return;}
  owner.startActivity(new Intent(owner,JavaCompilePage.class).putExtra("project",project).putExtra("sources",input));
 }

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  project=getIntent().getStringExtra("project");
  sources=new LinkedHashMap<>();
  try{
   JSONObject data=new JSONObject(getIntent().getStringExtra("sources"));
   Iterator<String> paths=data.keys();
   while(paths.hasNext()){
    String path=paths.next();
    sources.put(path,data.getString(path));
   }
  }catch(Exception invalid){finish();return;}
  LinearLayout page=NativeUi.page(this,"Java compiler",this::finish);
  LinearLayout jobs=NativeUi.card(page,project==null?"Java project":project);
  NativeUi.note(jobs,sources.size()+" Java files · Java 8 source · Android API 34 library");
  NativeUi.note(jobs,"Build an installable APK for a Luma Java starter project, or export class files for any supported Java project.");
  LinearLayout row=NativeUi.row(jobs);
  compile=NativeUi.button(row,"Compile Java",()->start(false));
  stop=NativeUi.button(row,"Stop",this::cancel);
  build=NativeUi.button(jobs,"Build Android APK",()->start(true));
  status=NativeUi.note(jobs,"Ready");
  status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
  LinearLayout diagnostics=NativeUi.card(page,"Diagnostics");
  report=NativeUi.text(diagnostics,"",14,0xffe1eafa);
  report.setTypeface(android.graphics.Typeface.MONOSPACE);
  report.setTextIsSelectable(true);
  copy=NativeUi.button(diagnostics,"Copy diagnostics",()->NativeUi.copy(this,"Java compiler diagnostics",report.getText().toString()));
  save=NativeUi.button(diagnostics,"Export class JAR",this::pickDestination);
  controls(false);
 }

 private void start(boolean apk){
  if(work!=null)return;
  artifact=null;
  apkArtifact=apk;
  cancelled=false;
  int ticket=++revision;
  status.setText("Compiling offline…");
  report.setText("");
  controls(true);
  work=MainActivity.worker.submit(()->{
   LumaJavaCompiler.Result result;
   try{
    LocalVision.release();
    OnDevice engine=MainActivity.engine;
    if(engine!=null)engine.close();
    File classpath=prepareLibrary(getApplicationContext());
    result=LumaJavaCompiler.compile(classpath,sources,()->cancelled||Thread.currentThread().isInterrupted());
    if(apk&&result.jar!=null&&!Thread.currentThread().isInterrupted()){
     runOnUiThread(()->{if(ticket==revision)status.setText("Packaging and signing APK…");});
     result=new LumaJavaCompiler.Result(LocalApkBuilder.build(getApplicationContext(),classpath,result.jar,
      project==null?"Luma Project":project),result.report);
    }
   }catch(Exception | LinkageError error){
    String message=error.getMessage();
    result=new LumaJavaCompiler.Result(null,"Compiler unavailable · "+(message==null?error.getClass().getSimpleName():message));
   }
   LumaJavaCompiler.Result done=result;
   runOnUiThread(()->{
    if(ticket!=revision||isFinishing()||isDestroyed())return;
    work=null;artifact=done.jar;
    report.setText(done.report);
    status.setText(artifact==null?(cancelled?"Stopped":"See diagnostics"):apk?"Signed APK ready":"Class files ready");
    controls(false);
   });
  });
 }

 static synchronized File prepareLibrary(Context context)throws IOException{
  File api=new File(context.getCacheDir(),API);
  if(api.isFile()&&api.length()>0)return api;
  File temporary=File.createTempFile("java-api",".tmp",context.getCacheDir());
  try{
   try(InputStream in=context.getAssets().open(API);OutputStream out=new FileOutputStream(temporary)){
    byte[] buffer=new byte[16384];
    int count;
    while((count=in.read(buffer))!=-1)out.write(buffer,0,count);
   }
   if(!temporary.renameTo(api))throw new IOException("Could not prepare the offline API library");
   return api;
  }finally{temporary.delete();}
 }

 private void cancel(){
  if(work==null)return;
  cancelled=true;
  revision++;
  work.cancel(true);
  work=null;
  status.setText("Stopped");
  controls(false);
 }

 private void controls(boolean running){
  compile.setEnabled(!running);stop.setEnabled(running);
  build.setEnabled(!running&&sources.containsKey(LocalApkBuilder.ENTRY));
  save.setText(apkArtifact?"Save APK":"Export class JAR");
  save.setEnabled(!running&&artifact!=null);
  copy.setEnabled(report.length()>0);
 }

 private void pickDestination(){
  String name=Chats.safe(project==null?"Luma Java":project);
  Intent pick=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
   .setType(apkArtifact?"application/vnd.android.package-archive":"application/java-archive")
   .putExtra(Intent.EXTRA_TITLE,name+(apkArtifact?".apk":".jar"));
  try{startActivityForResult(pick,EXPORT);}
  catch(RuntimeException unavailable){Chats.toast(this,"File picker unavailable");}
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=EXPORT||result!=RESULT_OK||data==null||data.getData()==null||artifact==null)return;
  try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){
   if(out==null)throw new IOException();
   out.write(artifact);
   status.setText(apkArtifact?"APK saved":"Class JAR exported");
  }catch(IOException | RuntimeException error){status.setText("Could not save the build");}
 }

 @Override protected void onDestroy(){
  cancel();
  super.onDestroy();
 }
}
