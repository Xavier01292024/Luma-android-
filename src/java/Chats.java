package app.a17.assistant;
import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.util.ArrayDeque;

enum Model { FAST, LARGER, CODER }
class OnDevice { void close(){} boolean ready(){return false;} boolean ready(Model model){return false;} Model selected(){return Model.FAST;} void select(Model model){} volatile Process process; String infer(String s)throws Exception{return s;} }
class MainActivity extends Activity {
 void portableRefresh(){}
 Chats.Live live;static java.util.concurrent.ExecutorService worker;static OnDevice engine;
 TextView voiceStatus;TextView status;android.speech.tts.TextToSpeech tts; Switch speak; LinearLayout settingsPanel;Button modelButton,talk;android.speech.SpeechRecognizer recognizer; Button edit;void stopAudio(){}void queuedChat(String text){}
 boolean shared; Button ask; private void toggleFloatStub(){} void toggleFloatTools(){}
 ScrollView historyScroll; JSONArray turns; boolean working; EditText input; TextView output; Button nextStep; ArrayDeque pendingSteps;
}
class Chats {
 static class Pane extends ScrollView {
  public Pane(Context c){super(c);}
  public boolean dispatchTouchEvent(MotionEvent e){
   int k=e.getActionMasked();
   getParent().requestDisallowInterceptTouchEvent(k!=1&&k!=3&&(canScrollVertically(1)||canScrollVertically(-1)));
   return super.dispatchTouchEvent(e);
  }
 }
 static int dp(View v,int x){return Math.round(x*v.getResources().getDisplayMetrics().density);}
 static void toast(Context a,String s){Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
 static void primary(Button b){style(b,true);}
 static void style(Button b){style(b,false);}
 static void style(Button b,boolean primary){
  android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
  int[][] specs={{android.R.attr.state_pressed},{android.R.attr.state_focused},{}};
  int[] colors={0xff385470,0xff253f5d,0xff192841};
  for(int i=0;i<3;i++){
   GradientDrawable bg=new GradientDrawable();bg.setColor(primary?(i==0?0xff40b6cf:0xff6edff6):colors[i]);bg.setCornerRadius(dp(b,14));
   if(i==1)bg.setStroke(dp(b,2),0xff7ce5ff);
   states.addState(specs[i],bg);
  }
  b.setBackground(states);b.setMinHeight(dp(b,48));b.setMinimumHeight(dp(b,48));
  b.setAllCaps(false);b.setGravity(Gravity.CENTER);
 }
 static void manageMic(MainActivity a){
  try{a.startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:"+a.getPackageName())));}
  catch(RuntimeException ex){toast(a,"Open Android Settings, then Apps and Luma.");}
 }
 static void cleared(MainActivity a){
  a.stopAudio();a.input.setText("");a.live.status.setText("Ready");sync(a);toast(a,"Current chat cleared");
 }
 static void refreshPanel(MainActivity a){
  Live l=a.live;if(l==null||l.download==null)return;
  String state=a.status.getText().toString();l.modelState.setText(state);
  boolean ready=MainActivity.engine.ready(),active=state.contains("Downloading")||PortableModels.installing();
  l.download.setText(PortableModels.installing()?"Preparing bundled model…":ready?"Model ready":active?"Downloading…":state.contains("paused")?"Retry download":"Download selected model");
  enable(l.download,!ready&&!active&&!a.working);
 }
 static void sendTool(MainActivity a,String request){
  if(a.working||!a.pendingSteps.isEmpty()||a.recognizer!=null){toast(a,"Finish the current action first");return;}
  if(!MainActivity.engine.ready()){missingModel(a);return;}
  if(request.length()>1600){toast(a,"Shorten the text to fit the 1,600 character limit");return;}
  a.queuedChat(request);
 }
 static void missingModel(final MainActivity a){
  new AlertDialog.Builder(a).setTitle("Download a local model").setMessage("Luma needs a model to reply. Your draft will stay here while you open Settings.")
   .setNegativeButton("Cancel",null).setPositiveButton("Open settings",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface dialog,int which){if(a.live.settings.isEnabled())a.live.settings.performClick();}
  }).show();
 }
 static final String APP="Build Android app: ",REVIEW="Review Android code: ",IMPROVE="Improve Luma: ";
 static String source(String text){
  int i=text.indexOf("```");if(i<0)return text.trim();
  int j=text.indexOf('\n',i+3);if(j<0)return text.trim();
  int end=text.indexOf("```",j);return text.substring(j+1,end<0?text.length():end).trim();
 }
 static void entry(java.util.zip.ZipOutputStream zip,String path,String body)throws java.io.IOException{
  zip.putNextEntry(new java.util.zip.ZipEntry(path));zip.write(body.getBytes("UTF-8"));zip.closeEntry();
 }
 static void project(java.io.OutputStream out,String code)throws java.io.IOException{
  java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(out);
  entry(z,"settings.gradle","pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }\nrootProject.name='LumaStarter'\ninclude ':app'\n");
  entry(z,"app/build.gradle","plugins { id 'com.android.application' version '8.7.3' }\nandroid {\n namespace 'local.luma.starter'\n compileSdk 35\n defaultConfig {\n applicationId 'local.luma.starter'\n minSdk 26\n targetSdk 35\n versionCode 1\n versionName '1.0'\n }\n}\n");
  entry(z,"app/src/main/AndroidManifest.xml","<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"><application android:label=\"Luma Starter\" android:theme=\"@android:style/Theme.Material.Light.NoActionBar\"><activity android:name=\".MainActivity\" android:exported=\"true\"><intent-filter><action android:name=\"android.intent.action.MAIN\"/><category android:name=\"android.intent.category.LAUNCHER\"/></intent-filter></activity></application></manifest>");
  entry(z,"app/src/main/java/local/luma/starter/MainActivity.java","package local.luma.starter;\n"+code.replaceAll("(?m)^\\s*package\\s+[\\w.]+\\s*;",""));
  entry(z,"README.md","Open this folder in Android Studio. Use JDK 17, Gradle 8.9 and SDK 35. The Gradle wrapper is not included. Review the generated Java source before building with gradle :app:assembleDebug. All exports use the same starter application ID. Change it before installing separate projects.");
  z.finish();z.flush();
 }
 static final String JAVA="app/src/main/java/local/luma/starter/";
 static final String MAIN=JAVA+"MainActivity.java";
 static JSONObject starter(String code)throws Exception{
  JSONObject files=new JSONObject();
  files.put("settings.gradle","pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }\nrootProject.name='LumaStarter'\ninclude ':app'\n");
  files.put("app/build.gradle","plugins { id 'com.android.application' version '8.7.3' }\nandroid {\n namespace 'local.luma.starter'\n compileSdk 35\n defaultConfig {\n applicationId 'local.luma.starter'\n minSdk 26\n targetSdk 35\n versionCode 1\n versionName '1.0'\n }\n}\n");
  files.put("app/src/main/AndroidManifest.xml","<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"><application android:label=\"Luma Starter\" android:theme=\"@android:style/Theme.Material.Light.NoActionBar\"><activity android:name=\".MainActivity\" android:exported=\"true\"><intent-filter><action android:name=\"android.intent.action.MAIN\"/><category android:name=\"android.intent.category.LAUNCHER\"/></intent-filter></activity></application></manifest>");
  files.put("app/src/main/java/local/luma/starter/MainActivity.java","package local.luma.starter;\n"+code.replaceAll("(?m)^\\s*package\\s+[\\w.]+\\s*;",""));
  files.put("README.md","Open this folder in Android Studio. Use JDK 17, Gradle 8.9 and SDK 35. The Gradle wrapper is not included. Review the generated Java source before building with gradle :app:assembleDebug. All exports use the same starter application ID. Change it before installing separate projects.");

  return files;
 }
 static void saveZip(java.io.OutputStream out,String json)throws Exception{
  JSONObject files=new JSONObject(json);
  java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(out);
  java.util.Iterator<String> keys=files.keys();
  while(keys.hasNext()){
   String path=keys.next();
   if(path.contains("..")||path.startsWith("/")||path.contains("\\"))throw new java.io.IOException();
   entry(z,path,files.getString(path));
  }
  z.finish();z.flush();
 }
 static class Editor extends EditText {
  android.graphics.Paint ink=new android.graphics.Paint(1);
  Editor(Context c){
   super(c);setBackgroundColor(0xff101929);setTextColor(0xffe1eafa);
   setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
   setTypeface(android.graphics.Typeface.MONOSPACE);setTextSize(14);setHorizontallyScrolling(true);
   setGravity(Gravity.TOP|Gravity.LEFT);setPadding(dp(this,48),dp(this,10),dp(this,16),dp(this,18));
   setVerticalScrollBarEnabled(true);setHorizontalScrollBarEnabled(true);
   ink.setColor(0xff8095b4);ink.setTextSize(getTextSize()*.8f);ink.setTypeface(android.graphics.Typeface.MONOSPACE);
  }
  protected void onDraw(android.graphics.Canvas c){
   super.onDraw(c);Layout lay=getLayout();if(lay==null)return;
   int x=getScrollX(),y=getScrollY(),pad=getTotalPaddingTop();
   ink.setColor(0xff101929);c.drawRect(x,y,x+dp(this,42),y+getHeight(),ink);ink.setColor(0xff8095b4);
   for(int n=lay.getLineForVertical(Math.max(0,y-pad));n<lay.getLineCount()&&lay.getLineTop(n)<y+getHeight();n++)
    c.drawText(String.valueOf(n+1),x+dp(this,6),pad+lay.getLineBaseline(n),ink);
  }
 }
 static final String[] LANG={"ADB","Java","C#","Kotlin","Python","JavaScript","TypeScript","C","C++","Go","Rust","Swift","Dart","PHP","Ruby","SQL","HTML","CSS","Bash","PowerShell","Lua","R","Scala","Perl","Objective-C","Visual Basic .NET","F#","Haskell","Elixir","Julia","Groovy","Gradle","XML","JSON","YAML","Markdown","React JSX","React TSX","Solidity","MATLAB","Assembly","Zig","Clojure","Erlang","Other"};
 static final String[] EXT={"adb.txt","java","cs","kt","py","js","ts","c","cpp","go","rs","swift","dart","php","rb","sql","html","css","sh","ps1","lua","r","scala","pl","m","vb","fs","hs","ex","jl","groovy","gradle","xml","json","yaml","md","jsx","tsx","sol","matlab.m","asm","zig","clj","erl","txt"};
 static final String[] MODES={"Write code","Debug","Explain","Review","Write tests","Convert to this language"};
 static String fileName(int lang,String code){
  if(lang==1){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("public\\s+(?:(?:abstract|final|sealed)\\s+)?(?:class|interface|enum|record)\\s+([A-Za-z_][A-Za-z0-9_]*)").matcher(code);
   if(m.find())return m.group(1)+".java";
  }
  return (lang==0?"commands":lang==2?"Program":lang==1||lang==3?"Main":lang==16?"index":"main")+"."+EXT[lang];
 }
 static int language(String path){
  String lower=path.toLowerCase(java.util.Locale.US);int found=LANG.length-1;
  for(int i=0;i<EXT.length;i++)if(lower.endsWith("."+EXT[i])&&(found==LANG.length-1||EXT[i].length()>EXT[found].length()))found=i;
  return found;
 }
 static int profile(String q){
  if(q.startsWith("Code ["))for(int i=0;i<LANG.length;i++)if(q.startsWith("Code ["+LANG[i]+"] "))return i;
  return -1;
 }
 static String task(int lang,int mode,String text){return "Code ["+LANG[lang]+"] "+(lang==0?new String[]{"Prepare commands","Troubleshoot","Explain","Review"}[mode]:MODES[mode])+"\n"+text;}
 static String guidance(int lang){
  if(lang==0)return "Android Debug Bridge support for the user's authorized test device. Explain each command, prerequisites and expected output. Do not claim execution. Prefer read-only diagnostics. Flag changes before suggesting them.";
  return "Act as a "+LANG[lang]+" developer. Follow the requested task. Use idiomatic syntax and appropriate standard libraries. For generation or conversion, give one complete fenced source file first. For debugging, explain the cause, repair and test. Never claim you ran the code.";
 }
 static class Guess {
  String first,second,left,right;
  Guess(String request){first=request;}
  Guess(String x,String a,String y,String b){first=x;left=a;second=y;right=b;}
 }
 static boolean hit(String s,String re){return java.util.regex.Pattern.compile(re,java.util.regex.Pattern.CASE_INSENSITIVE).matcher(s).find();}
 static int named(String text,int skip){
  String s=text.toLowerCase(java.util.Locale.US).replace("c sharp","c#").replace("csharp","c#").replace("c plus plus","c++").replace("golang","go").replace("node.js","javascript").replace("android debug bridge","adb");
  int best=-1,at=Integer.MAX_VALUE;
  for(int i=0;i<LANG.length-1;i++){
   String key=LANG[i].toLowerCase(java.util.Locale.US);
   if(i==skip)continue;
   String token=java.util.regex.Pattern.quote(key);
   if(key.equals("c"))token="c(?![+#])";
   if(key.equals("go")||key.equals("r")||key.equals("c")){
    if(!hit(s,"(?:^|\\b(?:in|to|using|with|write|learn|debug|review|explain|from|or) )"+token+"(?:$|[ .,:?])"))token="(?!)";
   }
   if(key.equals("go")&&!s.equals("go")&&!hit(s,"golang|go (code|program|function|module|package|compiler|routine|or )|(?:in|to|using|with|from|or) go(?:$|[ .,:?])"))token="(?!)";
   String ext=java.util.regex.Pattern.quote(EXT[i]);
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?<![a-z0-9_])"+token+"(?![a-z0-9_])|[a-z0-9_-]+\\."+ext+"(?![a-z0-9_])").matcher(s);
   if(m.find()&&m.start()<at){best=i;at=m.start();}
  }
  return best;
 }
 static int syntax(String s){
  if(hit(s,"using System|Console\\.Write|namespace [a-z]+\\s*\\{"))return 2;
  if(hit(s,"System\\.out|public (final )?class .*extends Activity|import java\\."))return 1;
  if(hit(s,"\\bfun \\w+\\(|\\bval \\w+ ?="))return 3;
  if(hit(s,"\\bdef \\w+\\(|print\\(|traceback \\(most recent"))return 4;
  if(hit(s,"std::|#include <iostream>"))return 8;
  if(hit(s,"#include <stdio"))return 7;
  if(hit(s,"console\\.log|=> *\\{|function \\w+\\("))return 5;
  if(hit(s,"select .+ from |create table "))return 15;
  if(hit(s,"<!doctype html|<html"))return 16;
  if(hit(s,"fn main\\(|println!"))return 10;
  if(hit(s,"package main|func main\\("))return 9;
  return -1;
 }
 static Guess infer(String text,int context,boolean codeOnly){
  String s=text.trim().toLowerCase(java.util.Locale.US);
  int lang=named(text,-1),sig=syntax(text);
  boolean convert=hit(s,"\\b(convert|translate|port|rewrite|migrate)\\b");
  boolean debug=hit(s,"\\b(fix|debug|error|exception|broken|crash(es)?|troubleshoot|fails?|bug|not working)\\b");
  boolean explain=hit(s,"\\b(explain|why|what does|how does|meaning|understand|what is)\\b");
  boolean review=hit(s,"\\b(review|audit|inspect|check)\\b");
  boolean tests=hit(s,"\\b(unit tests?|write tests?|test cases?|testing)\\b");
  boolean follow=hit(s,"\\b(this|it|that|same|previous|continue|again|instead|above)\\b");
  boolean app=hit(s,"\\bandroid (app|application)\\b")&&hit(s,"\\b(make|create|build|generate|write)\\b");
  boolean code=codeOnly||app||sig>=0||lang>=0||hit(s,"\\b(code|coding|script|programming|compiler|compile|algorithm|function|syntax)\\b");
  int mode=tests?4:debug?1:review?3:explain?2:0;
  if(convert){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\b(?:to|into|as)\\s+").matcher(s);
   int target=-1;while(m.find()){int n=named(s.substring(m.end()),-1);if(n>=0)target=n;}
   if(target>0)return new Guess(task(target,5,text));
  }
  if(lang>=0&&hit(s,"compare|difference between|which is better")&&named(text,lang)>=0)return new Guess(text);
  if(lang>=0&&s.contains(" or ")&&!hit(s,"compare|difference|better|which")){
   int alt=named(text,lang);
   if(alt>=0)return new Guess(task(lang,mode,text),"Use "+LANG[lang],task(alt,mode,text),"Use "+LANG[alt]);
  }
  if(lang<0)lang=sig;
  if(codeOnly&&context>=0&&named(text.split("\n",2)[0],-1)<0)lang=context;
  if(lang<0&&context>=0&&(code||debug||review||tests||(follow&&!s.startsWith("what time")&&hit(s,"fix|change|improve|update|continue|explain|again|same|instead|rewrite|make|add|remove|build|refactor"))))lang=context;
  if(app&&mode==0&&(lang<0||lang==1))return new Guess(APP+text);
  if(lang<0&&!code){
   if(hit(s,"^(help|help me|fix it|do it|make it better|improve this|continue|what next)\\W*$"))
    return new Guess("Continue the last task and suggest a concrete next step. "+text,"Continue the previous task","Review the last answer and suggest corrections. "+text,"Improve the previous answer");
   return new Guess(text);
  }
  if(lang<0&&hit(s,"android"))lang=3;
  if(lang<0&&mode==0&&!convert)
   return new Guess(task(4,0,text),"Write a Python solution",task(5,0,text),"Write a JavaScript solution");
  if(lang<0)lang=LANG.length-1;
  if(lang==0&&mode>3)mode=3;
  if(convert&&lang!=0&&!s.contains("rewrite"))return new Guess(task(1,5,text),"Convert to Java",task(2,5,text),"Convert to C#");
  if((s.equals(LANG[lang].toLowerCase(java.util.Locale.US))||sig>=0&&!debug&&!review&&!tests&&!explain&&!hit(s,"\\b(write|make|build|create|add|implement|generate|finish)\\b"))&&mode==0)
   return new Guess(task(lang,2,text),"Explain the "+LANG[lang]+" code",task(lang,3,text),"Review it for problems");
  return new Guess(task(lang,mode,text));
 }
 static int recent(MainActivity a){
  if(a.live.active!=null&&profile(a.live.active.question)>=0)return profile(a.live.active.question);
  for(int i=a.turns.length()-1;i>=0;i--){
   JSONObject item=a.turns.optJSONObject(i);if(item==null||item.optBoolean("interrupted"))continue;
   String q=item.optString("you");if(q.startsWith(APP))return 1;
   return profile(q);
  }
  return -1;
 }
 static void dispatch(MainActivity a,String q,boolean queued){
  if(queued&&a.working){a.live.queue.add(new Ticket(q));a.input.setText("");a.live.refresh();if(a.live.pages!=null)a.live.pages.bottom();return;}
  sendTool(a,q);
 }
 static void route(final MainActivity a,final String text,final int hint,final boolean codeOnly,final boolean queued){
  if(!queued&&text.length()<75&&text.toLowerCase(java.util.Locale.US).matches("^(?:please )?(?:(?:open|create|make) )?(?:a )?new [a-z0-9.+# ]+ file[.!]?$")){
   int fileLanguage=named(text,-1);if(fileLanguage>=0){openSource(a,fileLanguage,"");a.input.setText("");return;}
  }
  final Guess g=infer(text,hint,codeOnly);
  if(g.second==null){dispatch(a,g.first,queued);return;}
  final AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Waiting for your answer").setNegativeButton("Cancel request",null).create();
  LinearLayout wrap=new LinearLayout(a);wrap.setOrientation(1);int p=dp(wrap,16);wrap.setPadding(p,p,p,p);
  NativeUi.note(wrap,"Choose an option or type your answer to continue.");
  for(int i=0;i<2;i++){
   final boolean left=i==0;
   Button choice=button(a,left?g.left:g.right,new View.OnClickListener(){public void onClick(View v){dlg.dismiss();dispatch(a,left?g.first:g.second,queued);}});
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(wrap,8);wrap.addView(choice,lp);
  }
  final EditText custom=new EditText(a);custom.setHint("Or type what you meant");custom.setMaxLines(4);wrap.addView(custom);
  wrap.addView(button(a,"Send my reply",new View.OnClickListener(){public void onClick(View v){
   String note=custom.getText().toString().trim();if(note.length()==0||note.length()>1500){custom.setError("Enter 1 to 1,500 characters");return;}
   dlg.dismiss();Guess revised=infer(note,-1,false);
   int explicit=named(note,-1);
   String q=explicit>=0&&revised.second!=null?task(explicit,0,note):revised.second==null?revised.first:note;
   if(!note.equalsIgnoreCase(text)&&note.length()<1450&&(explicit>=0||note.length()<28))q+="\nOriginal request: "+clip(text,1450-note.length());
   dispatch(a,q,queued);
  }}));
  ScrollView scroll=new ScrollView(a);scroll.addView(wrap);dlg.setView(scroll);dlg.show();
 }
 static void chat(MainActivity a,String text){route(a,text,recent(a),false,false);}
 static void askCode(final MainActivity a,final int lang,final String selection){
  if(a.working||!a.pendingSteps.isEmpty()||a.recognizer!=null){toast(a,"Finish the current action first");return;}
  final EditText field=new EditText(a);field.setMinLines(3);field.setMaxLines(8);
  field.setText(a.input.getText().toString());field.setHint("Describe what you want or paste code");
  final AlertDialog dlg=new AlertDialog.Builder(a).setTitle(lang<0?"Ask Luma":LANG[lang]+" · Ask about this file").setView(field).setPositiveButton("Send",null).setNegativeButton("Cancel",null).show();
  dlg.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   String text=field.getText().toString().trim();
   if(text.isEmpty()||text.length()>1500){field.setError("Enter 1 to 1,500 characters");return;}
   if(!selection.isEmpty()&&text.length()<1450)text+="\n"+clip(selection,1450-text.length());
   dlg.dismiss();route(a,text,lang<0?recent(a):lang,true,false);
  }});
 }
 static String showQuestion(String q){
  if(profile(q)>=0&&q.indexOf('\n')>0)return q.substring(q.indexOf('\n')+1);
  return q;
 }
 static void adbHelp(final MainActivity a){
  final String commands="adb version\nadb devices -l\nadb shell getprop ro.build.version.release\nadb shell getprop ro.build.version.sdk";
  new AlertDialog.Builder(a).setTitle("ADB device checks").setMessage("Use Android SDK Platform Tools on your computer. Enable USB debugging on your test phone and approve that computer. These read-only commands show the tools version, connected devices, Android release and API level.\n\n"+commands+"\n\nRedact device serial numbers before sharing output.").setPositiveButton("Copy commands",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface d,int i){((android.content.ClipboardManager)a.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("ADB",commands));toast(a,"Copied");}
  }).setNegativeButton("Close",null).show();
 }
 static void openSource(MainActivity a,int lang,String text){
  try{new Studio(a,source(text),lang);}catch(Exception e){toast(a,"Could not create the source file");}
 }
 static final String RUNNER="<!doctype html><meta charset=\"utf-8\"><meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; script-src 'unsafe-inline' blob:; worker-src blob:; connect-src 'none'; style-src 'unsafe-inline'\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><style>body{background:#101929;color:#87e6ff;font:15px monospace;padding:10px}pre{white-space:pre-wrap;overflow-wrap:anywhere;color:#eef4ff}</style><strong id=\"state\">Running\u2026</strong><pre id=\"out\"></pre><script>\nconst statusLine=document.getElementById('state'),output=document.getElementById('out');\nconst code=new TextDecoder().decode(Uint8Array.from(atob('PAYLOAD'),c=>c.charCodeAt(0)));\nconst prefix=`'use strict';\nconst emitLine=(...args)=>postMessage(args.map(x=>{try{return typeof x==='string'?x:JSON.stringify(x)??String(x)}catch(e){return String(x)}}).join(' ').slice(0,4096));\nself.console={log:emitLine,info:emitLine,warn:emitLine,error:emitLine,debug:emitLine};\nself.print=emitLine;\n(async function(){\n`;\nlet worker,done=false,lines=0;\nfunction end(text){if(done)return;done=true;if(worker)worker.terminate();statusLine.textContent=text;}\ntry{\nconst src=prefix+code+'\\n})().then(v=>{if(v!==undefined)emitLine(v);postMessage(null)},e=>{emitLine(String(e));postMessage(false)});';\nworker=new Worker(URL.createObjectURL(new Blob([src],{type:'text/javascript'})));\nworker.onmessage=e=>{if(done)return;if(e.data===null)return end('Finished');if(e.data===false)return end('Error');if(typeof e.data!=='string')return;if(++lines>150||output.textContent.length>30000)return end('Output limit reached');output.textContent+=e.data+'\\n';};\nworker.onerror=e=>{output.textContent+=e.message||'Check your syntax';end('Error');};\nsetTimeout(()=>end('Stopped after 5 seconds'),5000);\n}catch(e){output.textContent=String(e);end('Runner unavailable');}\n</script>\n";
 static class Archive {
  JSONObject files=new JSONObject();int skipped;
 }
 static Archive extract(java.io.InputStream input)throws Exception{
  Archive result=new Archive();
  java.util.zip.ZipInputStream z=new java.util.zip.ZipInputStream(input);
  try{
   byte[] buf=new byte[8192];int count=0,total=0;java.util.zip.ZipEntry entry;
   while((entry=z.getNextEntry())!=null){
    String key=entry.getName();
    if(++count>160)throw new java.io.IOException("Limit: 160 entries");
    if(key.isEmpty()||key.length()>240||key.startsWith("/")||key.contains("..")||key.contains("\\")||key.contains(":")||key.matches("(?s).*\\p{Cntrl}.*"))throw new java.io.IOException("Unsafe archive path");
    java.io.ByteArrayOutputStream b=new java.io.ByteArrayOutputStream();int n,size=0;
    while((n=z.read(buf))!=-1){
     total+=n;size+=n;
     if(total>4194304)throw new java.io.IOException("Limit: 4 MB uncompressed");
     if(size<=131072)b.write(buf,0,n);
    }
    if(entry.isDirectory())continue;
    if(size>131072){result.skipped++;continue;}
    byte[] bytes=b.toByteArray();String text;
    try{text=java.nio.charset.Charset.forName("UTF-8").newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();}
    catch(java.nio.charset.CharacterCodingException ex){result.skipped++;continue;}
    if(text.indexOf(0)>=0){result.skipped++;continue;}
    if(result.files.has(key))throw new java.io.IOException("Duplicate archive path");
    if(result.files.length()>=64)throw new java.io.IOException("Limit: 64 text files");
    result.files.put(key,text);
   }
  }finally{z.close();}
  if(result.files.length()==0)throw new java.io.IOException("No UTF-8 text files under 128 KB found");
  return result;
 }
 static void importZip(final MainActivity a,int result,Intent data){
  if(result!=-1||data==null||data.getData()==null)return;
  final android.net.Uri uri=data.getData();final Studio owner=a.live.importer;
  toast(a,"Reading ZIP…");
  new Thread(new Runnable(){public void run(){
   try{
    final Archive archive=extract(a.getContentResolver().openInputStream(uri));
    a.runOnUiThread(new Runnable(){public void run(){
     if(a.isFinishing())return;
     if(owner!=null&&!owner.page.isShowing()){toast(a,"Reopen the editor and import again");return;}
     final SharedPreferences prefs=a.getSharedPreferences("ide_projects",0);
     int n=1;while(prefs.contains("p:Imported "+n))n++;
     String key="Imported "+stamp()+"-"+n;
     prefs.edit().putString("p:"+key,archive.files.toString()).apply();
     try{
      if(owner!=null){owner.save();owner.open(key);}
      else{prefs.edit().putString("current",key).apply();ide(a,null);}
      toast(a,archive.files.length()+" files imported · "+archive.skipped+" skipped");
     }catch(Exception e){toast(a,"Could not open imported files");}
    }});
   }catch(final Exception e){a.runOnUiThread(new Runnable(){public void run(){toast(a,"ZIP import failed: "+e.getMessage());}});}
  }}).start();
 }
 static boolean localRun(String path){
  String p=path.toLowerCase(java.util.Locale.US);
  return p.endsWith(".py")||p.endsWith(".js")||p.endsWith(".mjs")||p.endsWith(".html")||p.endsWith(".htm")||p.endsWith(".xhtml");
 }
 static String offlinePython(Context a)throws Exception{
  java.io.InputStream in=a.getAssets().open("python.html");java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();
  try{int n;byte[] part=new byte[16384];while((n=in.read(part))>0)buf.write(part,0,n);}finally{in.close();}
  return buf.toString("UTF-8");
 }
 static String typeFor(String suffix){
  if(suffix.equals("java"))return "text/x-java-source";
  if(suffix.equals("kt"))return "text/x-kotlin";
  if(suffix.equals("py"))return "text/x-python";
  if(suffix.equals("js")||suffix.equals("mjs"))return "application/javascript";
  if(suffix.equals("html")||suffix.equals("htm"))return "text/html";
  if(suffix.equals("cs"))return "text/x-csharp";
  if(suffix.equals("cpp"))return "text/x-c++src";
  if(suffix.equals("json"))return "application/json";
  return "text/plain";
 }
 static class Handoff {
  final Studio studio;final MainActivity a;final String content,file,mime,key;final boolean project;
  final java.util.LinkedHashMap<String,String> labels=new java.util.LinkedHashMap<String,String>();
  Handoff(Studio s,boolean zip){
   studio=s;a=s.a;project=zip;
   file=safe(zip?s.name+".zip":s.path.substring(s.path.lastIndexOf('/')+1));
   content=zip?s.files.toString():s.ed.getText().toString();
   String ext=file.substring(file.lastIndexOf('.')+1).toLowerCase(java.util.Locale.US);
   mime=zip?"application/zip":typeFor(ext);key=zip?"ide:project":"ide:file:"+ext;
  }
  Intent view(android.net.Uri uri,String type){
   return new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  }
  void find(String type){
   android.content.pm.PackageManager pm=a.getPackageManager();
   for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(view(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,type),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)){
    android.content.pm.ActivityInfo ai=r.activityInfo;
    if(ai==null||!ai.exported||ai.packageName.equals(a.getPackageName()))continue;
    String id=new ComponentName(ai.packageName,ai.name).flattenToString()+"|"+type;
    String title=r.loadLabel(pm).toString()+"  ·  "+ai.packageName;
    if(!labels.containsValue(title))labels.put(id,title);
   }
  }
  void open(boolean choose){
   if(!project&&(file.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(html?|xhtml)$"))){
    LumaBrowser.preview(a,file,content);
    return;
   }
   String last=studio.store.getString(key,"");
   if(!choose&&!last.isEmpty()){send(last);return;}
   find(mime);if(!project&&!mime.equals("text/plain"))find("text/plain");
   if(labels.isEmpty()){
    new AlertDialog.Builder(a).setTitle("No compatible app found").setMessage("You can export the project and import it into an IDE. Offline in Luma, Run supports MicroPython, JavaScript and static HTML.").setNegativeButton("Close",null).setPositiveButton("Export ZIP",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){try{studio.act(2);}catch(Exception e){toast(a,"Export unavailable");}}}).show();return;
   }
   final String[] ids=labels.keySet().toArray(new String[0]);
   new AlertDialog.Builder(a).setTitle(project?"Choose a ZIP importer":"Choose an IDE for "+file).setItems(labels.values().toArray(new String[0]),new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){confirm(ids[i]);}}).setNegativeButton("Cancel",null).show();
  }
  void confirm(final String id){
   new AlertDialog.Builder(a).setTitle("Open with "+labels.get(id)+"?").setMessage("Luma will save a copy in Download/Luma/IDE and share it with this app. Changes there stay separate. Only select a trusted IDE. Use its Run or Build command.").setNegativeButton("Cancel",null).setNeutralButton("Once",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){send(id);}}).setPositiveButton("Remember",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){studio.store.edit().putString(key,id).apply();send(id);}}).show();
  }
  void send(final String id){
   if(studio.sending)return;
   studio.sending=true;studio.info.setText("Preparing "+file+"…");
   new Thread(new Runnable(){public void run(){
    android.net.Uri created=null;
    try{
     android.content.ContentValues cv=new android.content.ContentValues();
     cv.put("_display_name",file);cv.put("mime_type",mime);cv.put("relative_path","Download/Luma/IDE/"+stamp()+"/");cv.put("is_pending",1);
     created=a.getContentResolver().insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
     if(created==null)throw new java.io.IOException();
     writeExport(a.getContentResolver().openOutputStream(created,"w"),content,project,project);
     cv.clear();cv.put("is_pending",0);
     if(a.getContentResolver().update(created,cv,null,null)<1)throw new java.io.IOException();
     final android.net.Uri uri=created;
     a.runOnUiThread(new Runnable(){public void run(){
      studio.sending=false;studio.state();if(!studio.page.isShowing()||a.isFinishing())return;
      try{int i=id.indexOf('|');ComponentName target=ComponentName.unflattenFromString(id.substring(0,i));
       if(target==null)throw new IllegalArgumentException();
       a.startActivity(view(uri,id.substring(i+1)).setComponent(target));
      }catch(RuntimeException e){studio.store.edit().remove(key).apply();toast(a,"App unavailable. Copy saved in Download/Luma/IDE.");open(true);}
     }});
    }catch(Exception e){
     if(created!=null)try{a.getContentResolver().delete(created,null,null);}catch(Exception ignored){}
     a.runOnUiThread(new Runnable(){public void run(){studio.sending=false;studio.state();toast(a,"Could not create IDE copy. Try Export instead.");}});
    }
   }}).start();
  }
 }
 static void runFile(MainActivity a,String path,String code){
  if(!localRun(path)){
   new AlertDialog.Builder(a).setTitle("Local runtime unavailable")
    .setMessage("Luma can run standalone JavaScript and MicroPython, and preview static HTML. For an Android, Java, or C# build, export the project or open it in a compatible IDE.")
    .setPositiveButton("Close",null).show();
   return;
  }
  if(code.trim().isEmpty()){toast(a,"The file is empty");return;}
  if(code.length()>CodeConsole.MAX_SOURCE){toast(a,"Run supports up to 128K characters");return;}
  String lower=path.toLowerCase(java.util.Locale.ROOT);
  if(lower.endsWith(".html")||lower.endsWith(".htm")||lower.endsWith(".xhtml"))LumaBrowser.preview(a,path,code);
  else CodeConsole.open(a,path,code);
 }
 static class Studio implements TextWatcher { boolean sending;
  final MainActivity a;final Dialog page;final SharedPreferences store;final Editor ed;
  final TextView info;final Button title;final LinearLayout tabs;
  JSONObject files;String name,path,query="";boolean loading;Button undo,redo,runLocal,autoCoding,saveButton;
  android.animation.ValueAnimator typing;
  ArrayDeque<String> past=new ArrayDeque<String>(),future=new ArrayDeque<String>();
  Studio(MainActivity activity,String code)throws Exception{this(activity,code,-1);}
  Studio(MainActivity activity,String code,int lang)throws Exception{
   a=activity;store=a.getSharedPreferences("ide_projects",0);
   page=new Dialog(a,android.R.style.Theme_Holo_NoActionBar){
    @Override public boolean onKeyShortcut(int key,KeyEvent event){
     if(event.isCtrlPressed()&&!event.isAltPressed()&&!event.isMetaPressed()){
      if(key==KeyEvent.KEYCODE_S){save();return true;}
      if(key==KeyEvent.KEYCODE_B){runLocal.performClick();return true;}
     }
     return super.onKeyShortcut(key,event);
    }
   };
   LinearLayout root=new LinearLayout(a);root.setOrientation(1);root.setBackgroundColor(0xff090e1b);
   int p=dp(root,8);root.setPadding(p,dp(root,44),p,dp(root,24));
   LinearLayout top=new LinearLayout(a);root.addView(top);
   add(top,"‹ Chat",0);title=add(top,"Projects",1);title.setSingleLine();title.setEllipsize(TextUtils.TruncateAt.END);
   title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));runLocal=add(top,"Run locally",11);
   tabs=strip(root);ed=new Editor(a);root.addView(ed,new LinearLayout.LayoutParams(-1,0,1));
   info=new TextView(a);info.setTextColor(0xffa9bfdd);info.setTextSize(12);info.setPadding(p,p,p,p);root.addView(info);
   LinearLayout tools=strip(root);autoCoding=add(tools,"Auto coding",21);saveButton=add(tools,"Save",9);
   add(tools,"Termux",20);add(tools,"Export",2);add(tools,"Open in IDE",16);add(tools,"Files",15);add(tools,"Get repo",18);add(tools,"Copy project path",19);add(tools,"GitHub",17);add(tools,"Extract ZIP",12);add(tools,"Review",3);add(tools,"Ask Luma",10);add(tools,"Find",4);undo=add(tools,"Undo",5);redo=add(tools,"Redo",6);
   add(tools,"Indent",7);add(tools,"+ File",8);
   ed.addTextChangedListener(this);
   page.setContentView(root);borders(page.getWindow(),root,8);page.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
   page.setOnDismissListener(d->{if(typing!=null)typing.cancel();save();if(a.live.importer==Studio.this)a.live.importer=null;});
   String current=store.getString("current","");
   if(lang>=0){
    int num=1;while(store.contains("p:"+LANG[lang]+" "+num))num++;
    name=LANG[lang]+" "+num;files=new JSONObject();String key=fileName(lang,code);files.put(key,code);load(key);save();
   }else if(code!=null){
    String prefix="From chat";int n=1;while(store.contains("p:"+prefix+" "+n))n++;
    create(prefix+" "+n,code);
   }else if(current.isEmpty()){
    name="First playground";
    files=new JSONObject().put("main.js","const numbers = [2, 4, 6];\nconsole.log(numbers.map(n => n * 2));");
    load("main.js");save();
   }else open(current);
   page.show();page.getWindow().setLayout(-1,-1);
  }
  LinearLayout strip(LinearLayout root){
   HorizontalScrollView h=new HorizontalScrollView(a);LinearLayout row=new LinearLayout(a);
   h.addView(row);root.addView(h,new LinearLayout.LayoutParams(-1,-2));return row;
  }
  Button add(LinearLayout row,String label,final int id){
   Button b=button(a,label,new View.OnClickListener(){public void onClick(View v){try{act(id);}catch(Exception e){toast(a,"Could not complete this action");}}});
   b.setMinWidth(0);b.setMinimumWidth(0);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
   lp.setMargins(3,5,3,5);row.addView(b,lp);return b;
  }
  void create(String key,String code)throws Exception{
   files=starter(code);name=key;load(MAIN);save();
  }
  void open(String key)throws Exception{
   JSONObject data=new JSONObject(store.getString("p:"+key,"{}"));if(data.length()==0)throw new JSONException("Missing file");
   files=data;name=key;String last=store.getString("f:"+key,MAIN);load(files.has(last)?last:files.keys().next());save();
  }
  void load(String file){
   path=file;title.setText(name+" ▾");past.clear();future.clear();loading=true;
   ed.setText(files.optString(path));ed.setSelection(0);ed.scrollTo(0,0);loading=false;
   tabs.removeAllViews();java.util.Iterator<String> keys=files.keys();
   while(keys.hasNext()){
    final String key=keys.next();Button tab=add(tabs,key.substring(key.lastIndexOf('/')+1),-1);
    if(path.equals(key)){primary(tab);tab.setTextColor(0xff09131c);}
    tab.setOnClickListener(v->{if(typing==null&&!path.equals(key)){save();load(key);save();}});
   }
   tabs.post(new Runnable(){public void run(){for(int i=0;i<tabs.getChildCount();i++){
    View v=tabs.getChildAt(i);if(((Button)v).getText().toString().equals(path.substring(path.lastIndexOf('/')+1)))((HorizontalScrollView)tabs.getParent()).scrollTo(v.getLeft(),0);
   }}});
   highlight();state();
  }
  void state(){
   enable(undo,!past.isEmpty());enable(redo,!future.isEmpty());
   runLocal.setText(language(path)==1?"Compile Java":"Run locally");
   info.setText("Saved locally   ·   "+ed.length()+" characters   ·   "+LANG[language(path)]);
  }
  void save(){
   if(path==null||loading)return;
   try{files.put(path,ed.getText().toString());
    store.edit().putString("current",name).putString("p:"+name,files.toString()).putString("f:"+name,path).apply();state();
   }catch(Exception e){info.setText("Save failed");}
  }
  public void beforeTextChanged(CharSequence s,int start,int count,int after){
   if(loading)return;if(past.size()>=40)past.removeFirst();past.addLast(s.toString());future.clear();
  }
  public void onTextChanged(CharSequence s,int i,int j,int k){}
  public void afterTextChanged(Editable s){if(!loading){save();ed.removeCallbacks(color);ed.postDelayed(color,250);}}
  Runnable color=new Runnable(){public void run(){highlight();}};
  void highlight(){
   Editable t=ed.getText();if(t.length()>40000)return;
   for(android.text.style.ForegroundColorSpan span:t.getSpans(0,t.length(),android.text.style.ForegroundColorSpan.class))t.removeSpan(span);
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("//[^\\n]*|\"[^\"\\n]*\"|\\b(class|import|package|public|private|static|final|namespace|using|async|await|var|let|const|def|fn|fun|function|type|struct|enum|impl|interface|extends|from|as|try|catch|except|raise|throw|switch|case|break|yield|export|require|module|val|protected|void|extends|int|boolean|if|else|for|while|new|return|true|false|null|this|super|android|application|activity)\\b").matcher(t);
   while(m.find()){
    int tint=m.group().startsWith("/")?0xff88a0ba:m.group().startsWith("\"")?0xffa4e5af:0xff85dfff;
    t.setSpan(new android.text.style.ForegroundColorSpan(tint),m.start(),m.end(),33);
   }
  }
  void prompt(final int id){
   final EditText field=new EditText(a);field.setSingleLine(true);
   field.setHint(id==4?"Search this file":id==8?"Helper.java, Program.cs, main.py…":"Project name");if(id==4)field.setText(query);
   new AlertDialog.Builder(a).setTitle(id==4?"Find in file":id==8?"New source file":"New Android project").setView(field).setNegativeButton("Cancel",null).setPositiveButton(id==4?"Find next":"Create",new DialogInterface.OnClickListener(){
    public void onClick(DialogInterface d,int i){
     String key=field.getText().toString().trim();if(key.isEmpty())return;
     try{
      if(id==4){
       query=key;String t=ed.getText().toString();int at=t.indexOf(key,Math.max(0,ed.getSelectionEnd()));if(at<0)at=t.indexOf(key);
       if(at<0){toast(a,"No match");return;}ed.requestFocus();ed.setSelection(at,at+key.length());ed.bringPointIntoView(at);return;
      }
      if(id==8){
       if(key.indexOf('.')<0)key+="."+EXT[language(path)];
       if(!key.matches("[A-Za-z_][A-Za-z0-9_.-]{0,64}")||key.contains("..")||key.endsWith(".")){toast(a,"Choose a simple file name with an extension");return;}
       boolean android=files.has(MAIN)&&key.endsWith(".java");
       String file=android?JAVA+key:key;
       if(files.has(file)){toast(a,"File already exists");return;}
       files.put(file,android?"package local.luma.starter;\n":"");load(file);save();return;
      }
      if(!key.matches("[A-Za-z0-9 _-]{1,40}")||store.contains("p:"+key)){toast(a,"Choose a unique name using letters, numbers, spaces or dashes");return;}
      create(key,"import android.app.Activity;\nimport android.os.Bundle;\nimport android.widget.TextView;\n\npublic class MainActivity extends Activity {\n    protected void onCreate(Bundle state) {\n        super.onCreate(state);\n        TextView title = new TextView(this);\n        title.setText(\"Hello from Luma\");\n        setContentView(title);\n    }\n}");
     }catch(Exception e){toast(a,"Could not open this project");}
    }
   }).show();
  }
  void filesMenu(){
   final Studio self=this;
   new AlertDialog.Builder(a).setTitle("Files").setItems(new String[]{"Open text or code as a copy","Export current file","Export project ZIP","Extract ZIP","Rename current file","Rename project","Save location"},new DialogInterface.OnClickListener(){
    public void onClick(DialogInterface d,int i){
     try{
      save();
      if(i==0){a.live.importer=self;a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),714);return;}
      if(i==1){
       String filename=safe(path.substring(path.lastIndexOf('/')+1));
       a.live.file=ed.getText().toString();a.live.zip=false;a.live.workspaceZip=false;
       destination(a,new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,filename));return;
      }
      if(i==6){a.live.saveLocation.performClick();return;}
      act(new int[]{0,0,2,12,14,13}[i]);
     }catch(Exception e){toast(a,"File operation unavailable");}
    }
   }).show();
  }
  void rename(final boolean project){
   final EditText field=new EditText(a);field.setSingleLine(true);field.setText(project?name:path.substring(path.lastIndexOf('/')+1));
   final AlertDialog box=new AlertDialog.Builder(a).setTitle(project?"Rename project":"Rename file").setMessage(project?"Exports use the project name.":"Renaming does not update source references.").setView(field).setNegativeButton("Cancel",null).setPositiveButton("Rename",null).show();
   box.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    String n=field.getText().toString().trim();if(n.isEmpty()||!safe(n).equals(n)||n.length()>76){field.setError("Enter a valid name up to 76 characters");return;}
    save();
    try{
     if(project){
      if(store.contains("p:"+n)){field.setError("That project name is in use");return;}
      store.edit().putString("p:"+n,files.toString()).putString("f:"+n,path).putString("current",n).remove("p:"+name).remove("f:"+name).apply();name=n;title.setText(n+" ▾");
     }else{
      String next=path.substring(0,path.lastIndexOf('/')+1)+n;
      if(files.has(next)){field.setError("That filename is in use");return;}
      files.put(next,files.getString(path));files.remove(path);load(next);save();
     }
     box.dismiss();
    }catch(Exception e){field.setError("Rename failed");}
   }});
  }
  void act(int id)throws Exception{
   if(typing!=null){
    if(id==21)typing.cancel();
    return;
   }
   if(id==0){page.dismiss();return;}
   if(id==21){autoCode();return;}
   if(id==15){filesMenu();return;}
   if(id==13||id==14){rename(id==13);return;}
   if(id==11){
    save();if(sending)return;
    if(language(path)==1)JavaCompilePage.open(a,name,files);
    else runFile(a,path,ed.getText().toString());
    return;
   }
   if(id==20){TermuxPage.open(a,clip(ed.getText().toString(),32000));return;}
   if(id==19){((android.content.ClipboardManager)a.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("Project path",name+"/"+path));toast(a,"Copied project path");return;}
   if(id==18){repositories(a);return;}
   if(id==17){Github.form(a,path,ed.getText().toString());return;}
   if(id==16){
    save();final Studio self=this;
    new AlertDialog.Builder(a).setTitle("Run & open").setItems(new String[]{"Open file with another app","Open project ZIP in another app","Run offline in Luma","Reset remembered apps","Desktop Android Studio instructions"},new DialogInterface.OnClickListener(){
     public void onClick(DialogInterface dialog,int i){
      try{
       if(i==0)new Handoff(self,false).open(true);
       if(i==1)new Handoff(self,true).open(false);
       if(i==2)runFile(a,path,ed.getText().toString());
       if(i==3){SharedPreferences.Editor change=store.edit();for(String k:store.getAll().keySet())if(k.startsWith("ide:"))change.remove(k);change.apply();toast(a,"Remembered apps cleared");}
       if(i==4)new AlertDialog.Builder(a).setTitle("Android Studio on a computer").setMessage("Export the Android project ZIP, transfer it to your computer and extract it. In Android Studio open the folder containing settings.gradle. Offline builds need a locally installed SDK, Gradle and cached dependencies.").setPositiveButton("Export ZIP",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){try{act(2);}catch(Exception e){toast(a,"Export unavailable");}}}).setNegativeButton("Close",null).show();
      }catch(Exception e){toast(a,"Could not open this file");}
     }
    }).show();return;
   }
   if(id==12){save();a.live.importer=this;a.startActivityForResult(new Intent("android.intent.action.OPEN_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip"),712);return;}
   if(id==10){
    if(a.working||a.input.length()>0){toast(a,"Finish the chat request or clear the draft first");return;}
    int start=ed.getSelectionStart(),finish=ed.getSelectionEnd();String selected=ed.getText().toString();
    if(start>=0&&finish>=0&&start!=finish)selected=selected.substring(Math.min(start,finish),Math.max(start,finish));
    save();page.dismiss();askCode(a,language(path),selected);return;
   }
   if(id==1){
    final java.util.ArrayList<String> choices=new java.util.ArrayList<String>();choices.add("+ New Android project");choices.add("+ JavaScript playground");choices.add("+ HTML preview");choices.add("+ Offline Python playground");choices.add("+ Java compiler example");
    for(String key:store.getAll().keySet())if(key.startsWith("p:"))choices.add(key.substring(2));
    new AlertDialog.Builder(a).setTitle("Projects").setItems(choices.toArray(new String[0]),new DialogInterface.OnClickListener(){
     public void onClick(DialogInterface d,int i){try{save();if(i==0)prompt(1);else if(i==1||i==2||i==3||i==4){
      int n=1;while(store.contains("p:Playground "+n))n++;
      name="Playground "+n;files=new JSONObject();String file=i==4?"Hello.java":i==3?"main.py":i==1?"main.js":"index.html";
      files.put(file,i==4?"public class Hello {\n    public static void main(String[] args) {\n        System.out.println(\"Hello from Luma\");\n    }\n}":i==3?"numbers = [2, 4, 6]\nprint([n * 2 for n in numbers])":i==1?"const numbers = [2, 4, 6];\nconsole.log('Doubled', numbers.map(n => n * 2));":"<h1>Hello from Luma</h1>");load(file);save();
     }else open(choices.get(i));}catch(Exception e){toast(a,"Could not open this project");}}
    }).show();return;
   }
   if(id==2){
    save();a.live.file=files.toString();a.live.zip=true;a.live.workspaceZip=true;
    Intent i=new Intent("android.intent.action.CREATE_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE,safe(name)+"-"+stamp()+".zip");
    destination(a,i);return;
   }
   int pos=Math.max(0,ed.getSelectionStart()),end=Math.max(0,ed.getSelectionEnd());
   if(id==3){
    if(a.working||a.input.length()>0||!a.pendingSteps.isEmpty()||a.recognizer!=null){toast(a,"Finish the chat action or clear your draft first");return;}
    String t=ed.getText().toString();if(pos!=end)t=t.substring(Math.min(pos,end),Math.max(pos,end));
    if(t.trim().isEmpty()||t.length()>1500){toast(a,"Select 1 to 1,500 characters to review");return;}
    page.dismiss();sendTool(a,task(language(path),3,t));return;
   }
   if(id==4||id==8){prompt(id);return;}
   if(id==5||id==6){
    ArrayDeque<String> from=id==5?past:future,to=id==5?future:past;
    if(from.isEmpty())return;to.addLast(ed.getText().toString());loading=true;ed.setText(from.removeLast());ed.setSelection(Math.min(pos,ed.length()));loading=false;save();highlight();return;
   }
   if(id==7){ed.getText().insert(pos,"    ");return;}
   if(id==9){save();toast(a,"Saved on this phone");}
  }
  void autoCode(){
   if(sending||a.working||!a.pendingSteps.isEmpty()||a.recognizer!=null){toast(a,"Finish the current action first");return;}
   if(!path.toLowerCase(java.util.Locale.ROOT).endsWith(".java")){toast(a,"Open a Java file to use auto coding");return;}
   if(!MainActivity.engine.ready()){missingModel(a);return;}
   EditText goal=new EditText(a);goal.setHint("Describe the change to this Java file");goal.setMinLines(2);goal.setMaxLines(5);
   goal.setFilters(new InputFilter[]{new InputFilter.LengthFilter(600)});
   new AlertDialog.Builder(a).setTitle("Auto coding")
    .setMessage("Luma updates the open Java file and compiles the project. It can retry compiler errors twice.")
    .setView(goal).setNegativeButton("Cancel",null)
    .setPositiveButton("Start",(dialog,which)->startAuto(goal.getText().toString().trim())).show();
  }
  void startAuto(String goal){
   if(goal.isEmpty()){toast(a,"Describe the change first");return;}
   if(sending||a.working||!MainActivity.engine.ready()){toast(a,"Model or workspace is busy");return;}
   save();
   final String originalProject=name,originalPath=path,originalFiles=files.toString();
   final java.util.LinkedHashMap<String,String> sources=new java.util.LinkedHashMap<>();
   try{
    java.util.Iterator<String> keys=files.keys();
    int size=0;
    while(keys.hasNext()){
     String key=keys.next();
     if(!key.toLowerCase(java.util.Locale.ROOT).endsWith(".java"))continue;
     String value=files.getString(key);size+=value.length();sources.put(key,value);
    }
    if(sources.size()>LumaJavaCompiler.MAX_FILES||size>LumaJavaCompiler.MAX_SOURCE_CHARS||ed.length()>5000){
     toast(a,"Auto coding supports up to 48 Java files and a 5,000-character open file");return;
    }
   }catch(JSONException error){toast(a,"Could not read project files");return;}
   LinearLayout view=new LinearLayout(a);view.setOrientation(LinearLayout.VERTICAL);
   int pad=dp(view,16);view.setPadding(pad,pad,pad,pad);
   TextView state=new TextView(a);state.setTextColor(-1);state.setTextIsSelectable(true);
   state.setText("Preparing local model…");view.addView(state);
   AlertDialog progress=new AlertDialog.Builder(a).setTitle("Auto coding · "+originalPath)
    .setView(view).setNegativeButton("Stop",null).create();
   final Job job=new Job(a,task(1,0,goal),false,()->{});
   sending=true;
   progress.setOnCancelListener(dialog->stopAuto(job));
   progress.setOnDismissListener(dialog->{if(sending)stopAuto(job);});
   progress.show();
   progress.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{stopAuto(job);progress.dismiss();});
   job.future=MainActivity.worker.submit(()->{
    running.set(job);
    String candidate=sources.get(originalPath),report="";
    boolean success=false;
    try{
     for(int attempt=1;attempt<=3;attempt++){
      check();
      final int step=attempt;
      a.runOnUiThread(()->{if(progress.isShowing())state.setText("Writing Java · attempt "+step+" of 3");});
      String prompt="Update the Java source file to satisfy the request. Return the complete source file only. "
       +"Preserve package, class name and existing functionality unless the request changes it.\nRequest: "+goal
       +"\nFile: "+originalPath+"\nSource:\n"+candidate
       +(report.isEmpty()?"":"\nCompiler errors to fix:\n"+clip(report,1600));
      candidate=source(MainActivity.engine.infer(prompt));
      check();
      if(candidate.isEmpty()||candidate.length()>LumaJavaCompiler.MAX_SOURCE_CHARS)throw new java.io.IOException("The model did not return a usable source file.");
      sources.put(originalPath,candidate);
      a.runOnUiThread(()->{if(progress.isShowing())state.setText("Compiling project · attempt "+step+" of 3");});
      MainActivity.engine.close();
      java.io.File api=JavaCompilePage.prepareLibrary(a.getApplicationContext());
      LumaJavaCompiler.Result result=LumaJavaCompiler.compile(api,sources,()->job.cancelled||Thread.currentThread().isInterrupted());
      check();
      report=result.report;
      if(result.jar!=null){success=true;break;}
     }
     final boolean compiled=success;
     final String output=candidate,diagnostics=report;
     a.runOnUiThread(()->{
      if(job.cancelled||!progress.isShowing())return;
      sending=false;
      if(!compiled){
       state.setText("Compilation failed after 3 attempts. Original file kept.\n\n"+diagnostics);
       progress.getButton(AlertDialog.BUTTON_NEGATIVE).setText("Close");return;
      }
      if(!page.isShowing()||!originalProject.equals(name)||!originalPath.equals(path)||!originalFiles.equals(files.toString())){
       state.setText("Project changed while Luma was working. The generated file was not applied.");return;
      }
      progress.dismiss();
      typeCompiledEdit(output);
     });
    }catch(Exception error){
     String message=error.getMessage();
     a.runOnUiThread(()->{
      if(!progress.isShowing()||job.cancelled)return;
      sending=false;state.setText("Stopped without applying changes. "+(message==null?"The local task failed.":message));
      progress.getButton(AlertDialog.BUTTON_NEGATIVE).setText("Close");
     });
    }finally{running.remove();}
   });
  }
  void typeCompiledEdit(String output){
   String original=ed.getText().toString();
   int selection=Math.max(0,ed.getSelectionStart());
   loading=true;
   ed.setEnabled(false);
   ed.setText("");
   autoCoding.setText("Stop typing");
   info.setText("Luma is typing a compiled edit…");
   pulse(ed,dp(ed,48),dp(ed,18));
   typing=android.animation.ValueAnimator.ofInt(0,output.length());
   typing.setDuration(Math.min(2400,Math.max(420,output.length()*12L)));
   typing.setInterpolator(new android.view.animation.LinearInterpolator());
   typing.addUpdateListener(frame->{
    int end=(Integer)frame.getAnimatedValue();
    if(end<output.length()&&Character.isLowSurrogate(output.charAt(end)))end--;
    Editable buffer=ed.getText();
    if(end>buffer.length()){
     buffer.append(output,buffer.length(),end);
     ed.setSelection(buffer.length());
    }
   });
   typing.addListener(new android.animation.AnimatorListenerAdapter(){
    private boolean cancelled;
    @Override public void onAnimationCancel(android.animation.Animator animation){cancelled=true;}
    @Override public void onAnimationEnd(android.animation.Animator animation){
     typing=null;
     if(cancelled){
      ed.setText(original);
      ed.setSelection(Math.min(selection,ed.length()));
     }else{
      if(past.size()>=40)past.removeFirst();
      past.addLast(original);
      future.clear();
     }
     loading=false;
     ed.setEnabled(true);
     autoCoding.setText("Auto coding");
     highlight();
     if(cancelled){state();return;}
     pulse(saveButton,saveButton.getWidth()/2,saveButton.getHeight()/2);
     saveButton.performClick();
     info.setText("Luma compiled the project and saved the edit.");
    }
   });
   typing.start();
  }
  void pulse(View view,int x,int y){
   GradientDrawable ring=new GradientDrawable();
   ring.setShape(GradientDrawable.OVAL);
   ring.setColor(0x226edff6);
   ring.setStroke(dp(view,2),0xff6edff6);
   view.getOverlay().add(ring);
   android.animation.ValueAnimator animation=android.animation.ValueAnimator.ofFloat(0f,1f);
   animation.setDuration(500);
   animation.addUpdateListener(frame->{
    float fraction=(Float)frame.getAnimatedValue();
    int size=dp(view,8)+(int)(dp(view,23)*fraction);
    ring.setBounds(x-size,y-size,x+size,y+size);
    ring.setAlpha((int)(255*(1f-fraction)));
   });
   animation.addListener(new android.animation.AnimatorListenerAdapter(){
    @Override public void onAnimationEnd(android.animation.Animator animation){view.getOverlay().remove(ring);}
   });
   animation.start();
  }
  void stopAuto(Job job){
   job.cancelled=true;
   if(job.future!=null)job.future.cancel(true);
   Process process=MainActivity.engine.process;
   if(process!=null)process.destroy();
   sending=false;
  }
 }
 static void ide(MainActivity a,String text){
  try{new Studio(a,text==null?null:source(text));}catch(Exception ex){toast(a,"Unable to open editor");}
 }
 static String readText(java.io.InputStream in)throws Exception{
  if(in==null)throw new java.io.IOException("Cannot open file");
  java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
  try{
   byte[] b=new byte[8192];int n;
   while((n=in.read(b))!=-1){if(bytes.size()+n>131072)throw new java.io.IOException("Choose a file up to 128 KB");bytes.write(b,0,n);}
  }finally{in.close();}
  String text=java.nio.charset.Charset.forName("UTF-8").newDecoder().decode(java.nio.ByteBuffer.wrap(bytes.toByteArray())).toString();
  if(text.indexOf(0)>=0)throw new java.io.IOException("Choose UTF-8 text or source code");
  return text;
 }
 static void opened(final MainActivity a,int result,Intent data){
  if(result!=-1||data==null||data.getData()==null)return;
  final Studio owner=a.live.importer;final android.net.Uri uri=data.getData();
  if(owner==null){toast(a,"Reopen Files and select the file again");return;}
  new Thread(new Runnable(){public void run(){
   try{
    String name="Imported.txt";
    android.database.Cursor cursor=a.getContentResolver().query(uri,new String[]{"_display_name"},null,null,null);
    if(cursor!=null)try{if(cursor.moveToFirst()&&!cursor.isNull(0))name=cursor.getString(0);}finally{cursor.close();}
    final String filename=safe(name),text=readText(a.getContentResolver().openInputStream(uri));
    a.runOnUiThread(new Runnable(){public void run(){
     if(!owner.page.isShowing())return;
     try{
      owner.save();String base=filename.lastIndexOf('.')>0?filename.substring(0,filename.lastIndexOf('.')):filename;String key=base;
      int n=1;while(owner.store.contains("p:"+key))key=base+" ("+(++n)+")";
      owner.files=new JSONObject().put(filename,text);owner.name=key;owner.load(filename);owner.save();toast(a,"Opened a local copy");
     }catch(Exception e){toast(a,"Could not import this file");}
    }});
   }catch(Exception e){a.runOnUiThread(new Runnable(){public void run(){toast(a,"Choose UTF-8 text or source code up to 128 KB");}});}
  }}).start();
 }
 static String safe(String name){
  String s=name.trim().replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]","_").replaceAll("\\.{2,}",".").replaceAll("^\\.+|[. ]+$","");
  if(s.isEmpty())s="Luma";
  if(s.length()>100){int k=s.lastIndexOf('.');s=s.substring(0,84)+(k>0&&s.length()-k<16?s.substring(k):"");}
  return s;
 }
 static String stamp(){return new java.text.SimpleDateFormat("yyyyMMdd-HHmmss-SSS",java.util.Locale.US).format(new java.util.Date());}
 static String category(String name){
  String n=name.toLowerCase(java.util.Locale.US);
  if(n.endsWith(".zip"))return "Projects";
  if(n.endsWith(".txt")||n.endsWith(".md"))return "Notes";
  return "Source";
 }
 static boolean broad(){return android.os.Build.VERSION.SDK_INT>=30&&android.os.Environment.isExternalStorageManager();}
 static String folder(MainActivity a){return a.getPreferences(0).getString("exportTree","");}
 static String place(String key){
  if(key.isEmpty())return "Ask where to save";
  if(key.equals("local"))return "Documents/Luma";
  try{return android.provider.DocumentsContract.getTreeDocumentId(android.net.Uri.parse(key)).replace("primary:","Internal storage/");}
  catch(Exception e){return "Selected folder";}
 }
 static void location(MainActivity a){
  if(a.live==null||a.live.where==null)return;
  a.live.where.setText("Exports · "+place(folder(a))+"\nDownloads · Download/Luma\nProjects and chats · private app storage\nAll files access · "+(broad()?"Allowed":"Off"));
 }
 static void setFolder(MainActivity a,String key){
  String old=folder(a);a.getPreferences(0).edit().putString("exportTree",key).apply();
  if(old.startsWith("content:")&&!old.equals(key))try{a.getContentResolver().releasePersistableUriPermission(android.net.Uri.parse(old),3);}catch(Exception ignored){}
  location(a);
 }
 static void picked(MainActivity a,int result,Intent data){
  if(result!=-1||data==null||data.getData()==null)return;
  try{
   if((data.getFlags()&3)!=3)throw new SecurityException();
   a.getContentResolver().takePersistableUriPermission(data.getData(),3);
   setFolder(a,data.getData().toString());toast(a,"Export folder saved");
  }catch(Exception e){toast(a,"Choose a writable folder that supports persistent access");}
 }
 static void special(final MainActivity a){
  if(android.os.Build.VERSION.SDK_INT<30){toast(a,"Choose an export folder on this Android version");return;}
  new AlertDialog.Builder(a).setTitle("All files access").setMessage("Android can allow Luma to read and change most shared files. This is optional for direct exports to Documents/Luma. You can choose one folder instead. Other apps’ private data stays protected.").setNegativeButton("Cancel",null).setPositiveButton("Android settings",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
   try{a.startActivity(new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION",android.net.Uri.parse("package:"+a.getPackageName())));}
   catch(Exception e){try{a.startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"));}catch(Exception err){toast(a,"Use Settings → Apps → Special access → All files access");}}
  }}).show();
 }
 static void storage(final MainActivity a,LinearLayout panel){
  section(panel,"Files & special access");a.live.where=label(panel,"",false);location(a);
  setting(panel,a.live.saveLocation=button(a,"Save location",new View.OnClickListener(){public void onClick(View v){
   new AlertDialog.Builder(a).setTitle("Default export location").setItems(new String[]{"Choose a folder…","Ask every time","Documents/Luma · all files access"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
    if(i==1){setFolder(a,"");return;}
    if(i==2){if(broad())setFolder(a,"local");else special(a);return;}
    try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(3|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION|Intent.FLAG_GRANT_PREFIX_URI_PERMISSION),713);}
    catch(Exception e){toast(a,"Folder picker unavailable");}
   }}).show();
  }}));
  setting(panel,button(a,"Manage all files access",new View.OnClickListener(){public void onClick(View v){special(a);}}));
  setting(panel,button(a,"App permissions & special access",new View.OnClickListener(){public void onClick(View v){
   new AlertDialog.Builder(a).setTitle("Android access").setItems(new String[]{"App permissions","Display over other apps","Default assistant"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){
    if(which==0){manageMic(a);return;}
    try{a.startActivity(which==1?new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+a.getPackageName())):new Intent("android.settings.VOICE_INPUT_SETTINGS"));}
    catch(Exception e){manageMic(a);}
   }}).show();
  }}));
  setting(panel,button(a,"Open downloads",new View.OnClickListener(){public void onClick(View v){downloads(a);}}));
 }
 static void writeExport(java.io.OutputStream stream,String code,boolean projectZip,boolean workspace)throws Exception{
  if(stream==null)throw new java.io.IOException();
  try{if(workspace)saveZip(stream,code);else if(projectZip)project(stream,code);else stream.write(code.getBytes("UTF-8"));}finally{stream.close();}
 }
 static void destination(final MainActivity a,final Intent picker){
  final String key=folder(a);
  if(key.isEmpty()){a.startActivityForResult(picker,711);return;}
  final EditText field=new EditText(a);field.setSingleLine(true);field.setText(picker.getStringExtra(Intent.EXTRA_TITLE));
  final AlertDialog box=new AlertDialog.Builder(a).setTitle("Save to "+place(key)).setView(field).setNegativeButton("Cancel",null).setNeutralButton("Save as…",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
   try{a.startActivityForResult(picker.putExtra(Intent.EXTRA_TITLE,safe(field.getText().toString())),711);}catch(Exception e){toast(a,"File picker unavailable");}
  }}).setPositiveButton("Save",null).show();
  box.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   final String name=safe(field.getText().toString());
   if(!name.equals(field.getText().toString())||(a.live.zip&&!name.toLowerCase(java.util.Locale.US).endsWith(".zip"))){field.setError("Use a valid filename and keep its extension");return;}
   final String body=a.live.file;final boolean zip=a.live.zip,workspace=a.live.workspaceZip;
   if(body==null)return;box.dismiss();a.live.file=null;a.live.workspaceZip=false;
   new Thread(new Runnable(){public void run(){
    java.io.File created=null;android.net.Uri document=null;
    try{
     String display;
     if(key.equals("local")){
      if(!broad())throw new SecurityException();
      java.io.File dir=new java.io.File(android.os.Environment.getExternalStoragePublicDirectory("Documents"),"Luma/"+category(name));
      if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException();
      java.io.File target=new java.io.File(dir,name);
      if(!target.createNewFile()){
       int dot=name.lastIndexOf('.');if(dot<0)dot=name.length();
       target=new java.io.File(dir,name.substring(0,dot)+"-"+stamp()+name.substring(dot));if(!target.createNewFile())throw new java.io.IOException();
      }
      created=target;writeExport(new java.io.FileOutputStream(target),body,zip,workspace);display="Documents/Luma/"+category(name)+"/"+target.getName();
     }else{
      android.net.Uri tree=android.net.Uri.parse(key);
      android.net.Uri parent=android.provider.DocumentsContract.buildDocumentUriUsingTree(tree,android.provider.DocumentsContract.getTreeDocumentId(tree));
      document=android.provider.DocumentsContract.createDocument(a.getContentResolver(),parent,picker.getType(),name);
      if(document==null)throw new java.io.IOException();
      writeExport(a.getContentResolver().openOutputStream(document,"wt"),body,zip,workspace);display=place(key);
     }
     final String saved=display;a.runOnUiThread(new Runnable(){public void run(){toast(a,"Saved in "+saved);}});
    }catch(Exception e){
     if(created!=null)created.delete();
     if(document!=null)try{android.provider.DocumentsContract.deleteDocument(a.getContentResolver(),document);}catch(Exception ignored){}
     a.runOnUiThread(new Runnable(){public void run(){
      if(a.isFinishing())return;
      new AlertDialog.Builder(a).setTitle("Folder unavailable").setMessage("Choose another location for this export.").setNegativeButton("Cancel",null).setPositiveButton("Save as…",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
       a.live.file=body;a.live.zip=zip;a.live.workspaceZip=workspace;try{a.startActivityForResult(picker.putExtra(Intent.EXTRA_TITLE,name),711);}catch(Exception x){toast(a,"File picker unavailable");}
      }}).show();
     }});
    }
   }}).start();
  }});
 }
 static void export(final MainActivity a,String text,boolean app,int lang){
  String code=source(text);
  if(app&&!code.matches("(?s).*\\bclass\\s+MainActivity\\s+extends\\s+(android\\.app\\.)?Activity\\b.*")){
   toast(a,"Expected a Java MainActivity. Revise the reply or save the source separately.");return;
  }
  a.live.workspaceZip=false;a.live.file=code;a.live.zip=app;
  Intent i=new Intent("android.intent.action.CREATE_DOCUMENT").addCategory(Intent.CATEGORY_OPENABLE);
  i.setType(app?"application/zip":"text/plain");i.putExtra(Intent.EXTRA_TITLE,app?"Luma-Android-"+stamp()+".zip":lang>=0?fileName(lang,code):code.contains("class MainActivity")?(code.contains("fun onCreate")?"MainActivity.kt":"MainActivity.java"):"Luma-Reply-"+stamp()+".txt");
  try{destination(a,i);}catch(RuntimeException e){a.live.file=null;toast(a,"No document picker available");}
 }
 static void saved(final MainActivity a,int result,Intent data){
  final String code=a.live.file;final boolean zip=a.live.zip,workspaceZip=a.live.workspaceZip;a.live.workspaceZip=false;a.live.file=null;
  if(result!=-1||data==null||data.getData()==null)return;
  if(code==null){toast(a,"Select Save again");return;}
  final android.net.Uri uri=data.getData();
  new Thread(new Runnable(){public void run(){
   try{
    java.io.OutputStream stream=a.getContentResolver().openOutputStream(uri,"wt");
    try{if(workspaceZip)saveZip(stream,code);else if(zip)project(stream,code);else stream.write(code.getBytes("UTF-8"));}finally{stream.close();}
    a.runOnUiThread(new Runnable(){public void run(){toast(a,"Saved");}});
   }catch(Exception e){a.runOnUiThread(new Runnable(){public void run(){toast(a,"Could not save the file");}});}
  }}).start();
 }
 static String remembered(String saved,boolean code){return saved!=null?saved:code?"Be concise. Preserve features. Make small changes with standard APIs. Handle errors, cancellation and privacy. Give one regression test with input and expected result. Separate tested results from assumptions. Avoid invented dependencies.":"";}
 static void rules(final MainActivity a){
  final EditText text=new EditText(a);text.setMinLines(3);text.setMaxLines(6);text.setHint("Example: Use Java and explain how to test changes.");
  text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
  text.setText(remembered(a.getPreferences(0).getString("corrections",null),true));
  new AlertDialog.Builder(a).setTitle("Remembered corrections").setMessage("Default guidance applies to code. Saving custom guidance applies it to future chats on this device. Clear and save to disable.").setView(text).setNegativeButton("Cancel",null).setPositiveButton("Save",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface d,int i){a.getPreferences(0).edit().putString("corrections",text.getText().toString().trim()).apply();toast(a,"Preferences updated");}
  }).show();
 }
 static void revise(final MainActivity a,final String request,final String answer){
  if(a.working||a.input.length()>0){toast(a,"Finish the request or send your draft first");return;}
  final EditText text=new EditText(a);text.setHint("What should change?");text.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
  new AlertDialog.Builder(a).setTitle("Revise this answer").setView(text).setNegativeButton("Cancel",null).setPositiveButton("Revise",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface d,int i){
    String note=text.getText().toString().trim();if(note.isEmpty()){toast(a,"Enter a correction");return;}
    sendTool(a,clip(request,370)+"\nPrevious attempt: "+clip(answer,800)+"\nCorrection: "+note);
   }
  }).show();
 }
 static class Github {
  static final java.util.concurrent.atomic.AtomicBoolean busy=new java.util.concurrent.atomic.AtomicBoolean();
  static void choose(final Activity a,final String reply){
   java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?ms)^[ \\t]*```([^\\r\\n]*)\\r?\\n(.*?)^[ \\t]*```[ \\t]*\\r?$").matcher(reply);
   final java.util.ArrayList<String> parts=new java.util.ArrayList<>(),labels=new java.util.ArrayList<>();
   while(m.find()){parts.add(m.group(2));labels.add("Block "+parts.size()+"  "+m.group(1).trim());}
   if(parts.isEmpty()){form(a,"",reply);return;}
   parts.add(reply);labels.add("Entire reply");
   new AlertDialog.Builder(a).setTitle("Save to GitHub").setItems(labels.toArray(new String[0]),new DialogInterface.OnClickListener(){
    public void onClick(DialogInterface d,int i){form(a,"",parts.get(i));}
   }).show();
  }
  static EditText field(LinearLayout box,String hint,String value){
   EditText e=new EditText(box.getContext());e.setHint(hint);e.setSingleLine();e.setSaveEnabled(false);e.setText(value);box.addView(e);return e;
  }
  static boolean valid(String repo,String path){
   return repo.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+")&&!repo.matches(".+/\\.{1,2}")&&path.matches("[A-Za-z0-9_@.+-]+(/[A-Za-z0-9_@.+-]+)*")&&!path.matches("(.*/)?\\.{1,2}(/.*)?")&&!path.toLowerCase(java.util.Locale.ROOT).startsWith(".github/workflows/");
  }
  static void form(final Activity a,String filename,String content){
   ScrollView scroll=new ScrollView(a);LinearLayout box=new LinearLayout(a);box.setOrientation(1);int p=dp(box,18);box.setPadding(p,p,p,p);scroll.addView(box);
   TextView tip=new TextView(a);tip.setText("Creates one new file on the default branch. Public repositories are visible to everyone. Check sources, licenses and secrets before saving.");box.addView(tip);
   final EditText repo=field(box,"owner/repository",""),path=field(box,"Folder/file.ext",filename);
   final EditText code=new EditText(a);code.setHint("File contents");code.setTypeface(android.graphics.Typeface.MONOSPACE);code.setTextSize(14);code.setGravity(Gravity.TOP);code.setText(content);box.addView(code,new LinearLayout.LayoutParams(-1,dp(box,175)));code.setOnTouchListener(new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){v.getParent().requestDisallowInterceptTouchEvent(e.getActionMasked()==2);return false;}});
   TextView help=new TextView(a);help.setText("Use a fine-grained GitHub token with Contents read and write for this repository. Luma does not save it.");box.addView(help);
   final EditText token=field(box,"GitHub token","");token.setInputType(129);token.setImportantForAutofill(2);token.setImeOptions(0x1000000);
   final AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Save to GitHub").setView(scroll).setNeutralButton("Sign in",(d,i)->SettingsHome.signIn(a,"https://github.com/login")).setNegativeButton("Cancel",null).setPositiveButton("Review",null).create();
   dialog.getWindow().addFlags(8192);dialog.show();
   dialog.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    final String r=repo.getText().toString().trim(),f=path.getText().toString().trim(),body=code.getText().toString(),key=token.getText().toString().trim();
    if(!valid(r,f)){toast(a,"Check owner/repo and file path. Use simple names without spaces or workflow files.");return;}
    if(body.trim().isEmpty()||body.length()>1000000||!key.matches("[A-Za-z0-9_]+")){toast(a,"Enter a token and 1–1,000,000 characters of content.");return;}
    new AlertDialog.Builder(a).setTitle("Commit new file?").setMessage(r+"\n"+f+"\n\n"+body.length()+" characters · default branch\nExisting files will be left unchanged.").setNegativeButton("Back",null).setPositiveButton("Commit",new DialogInterface.OnClickListener(){
     public void onClick(DialogInterface d,int i){
      if(!busy.compareAndSet(false,true)){toast(a,"A GitHub save is already running");return;}
      token.setText("");dialog.dismiss();toast(a,"Saving to GitHub…");
      new Thread(new Runnable(){public void run(){
       final String result=send(r,f,body,key);busy.set(false);
       a.runOnUiThread(new Runnable(){public void run(){if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("GitHub").setMessage(result+"\n\n"+r+"/"+f).setPositiveButton("OK",null).show();}});
      }}).start();
     }
    }).show();
   }});
  }
  static String send(String repo,String file,String text,String key){
   java.net.HttpURLConnection c=null;
   try{
    c=(java.net.HttpURLConnection)new java.net.URL("https://api.github.com/repos/"+repo+"/contents/"+android.net.Uri.encode(file,"/")).openConnection();
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(25000);c.setRequestMethod("PUT");c.setDoOutput(true);
    c.setRequestProperty("Authorization","Bearer "+key);c.setRequestProperty("User-Agent","Luma-Android");c.setRequestProperty("Content-Type","application/json");
    byte[] bytes=new JSONObject().put("message","Add "+file+" from Luma").put("content",android.util.Base64.encodeToString(text.getBytes("UTF-8"),2)).toString().getBytes("UTF-8");
    c.setFixedLengthStreamingMode(bytes.length);try(java.io.OutputStream out=c.getOutputStream()){out.write(bytes);}
    int status=c.getResponseCode();
    if(status==201)return "File committed successfully.";
    if(status==401||status==403||status==404)return "Check repository, token, write permissions and branch rules ("+status+").";
    if(status==422||status==409)return "File may already exist or the branch rejected the change. Check the path and repository.";
    return "GitHub returned "+status+". Check the repository before retrying.";
   }catch(Exception ex){return "Could not confirm the save. Check your connection and repository before retrying.";}
   finally{if(c!=null)c.disconnect();}
  }
 }
 static void actions(final MainActivity a,final String q,final String reply){
  final boolean app=q.startsWith(APP);
  final java.util.ArrayList<String> entries=new java.util.ArrayList<>(java.util.Arrays.asList(app
   ?new String[]{"Revise","Remember corrections","Save source","Export Android project","Open in editor","Save to GitHub","Save reply on device"}
   :new String[]{"Revise","Remember corrections","Save text or code","Open in editor","Save to GitHub","Save reply on device"}));
  final java.util.ArrayList<String> links=LumaBrowser.replyLinks(reply);
  final int linkAction=entries.size();
  if(!links.isEmpty())entries.add("Open page links");
  LumaHelp.showOptions(new AlertDialog.Builder(a).setTitle("Reply actions").setItems(entries.toArray(new String[0]),(dialog,i)->{
   if(i==linkAction){LumaBrowser.chooseLink(a,links);return;}
   if(i==(app?6:5))SavedReplies.save(a,q,reply);
   else if(i==(app?5:4))Github.choose(a,reply);
   else if(i==0)revise(a,q,reply);
   else if(i==1)rules(a);
   else if(i==(app?4:3)){
    if(profile(q)>=0)openSource(a,profile(q),reply);
    else ide(a,reply);
   }else export(a,reply,i==3,profile(q));
  }));
 }
 static boolean coding(String q){return profile(q)>=0||q.startsWith(APP)||q.startsWith(REVIEW)||q.startsWith(IMPROVE);}
 static int tokens(){
  Job j=running.get();return j!=null&&j.question.startsWith(APP)?1024:j!=null&&coding(j.question)?640:192;
 }
 static String develop(OnDevice model,String q,String prefs,boolean team)throws Exception{
  boolean app=q.startsWith(APP);
  if(app&&running.get()!=null)return androidSource(model,q.substring(APP.length()),running.get().a);
  String goal=profile(q)>=0?guidance(profile(q)):app?"Write one complete short Java file. Start with imports. Use public class MainActivity extends Activity, only android SDK views, programmatic UI, no resources or dependencies, no package line. Return only Java.":q.startsWith(REVIEW)?"Review the supplied Android code. Identify the most important bug, give a minimal fix and test.":"Propose a specific Luma app improvement, implementation steps and a regression test. Do not claim to have changed the installed app.";
  String input=goal+"\n"+prefs+q;
  if(team){phase("Planning implementation");String plan=model.infer("Give a two-line plan for "+q);input+="\nPlan: "+clip(plan,160);}
  phase(profile(q)>=0?"Working on "+LANG[profile(q)]:app?"Writing MainActivity.java":"Reviewing Android changes");
  String draft=model.infer(input);
  if(!team||draft.isEmpty())return draft;
  phase("Checking proposed changes");
  String fixed=model.infer(goal+"\n"+prefs+clip(q,450)+"\nCorrect errors in this draft. Return the full result.\n"+clip(draft,2400));
  return fixed.isEmpty()||(app&&!fixed.contains("class MainActivity"))?draft:fixed;
 }
 static String androidSource(OnDevice model,String request,MainActivity activity)throws Exception{
  String code="";
  String diagnostic="";
  java.io.File api=JavaCompilePage.prepareLibrary(activity.getApplicationContext());
  boolean stopwatch=request.trim().matches("(?i)(?:a\\s+)?stop\\s*watch(?:\\s+app)?[.!]?");
  if(stopwatch)try(java.io.InputStream sample=activity.getAssets().open("luma-stopwatch.java")){
   code=readText(sample);
  }
  for(int attempt=1;attempt<=3;attempt++){
   if(!stopwatch||attempt>1){
    phase(attempt==1?"Writing the Android activity":"Fixing compiler errors");
    code=source(model.infer("Write complete Java for one native Android screen. Use package local.luma.starter, "
     +"public class MainActivity extends android.app.Activity, onCreate(Bundle), and programmatic views. "
     +"Return the entire Java file in one code block. Use Android SDK classes only.\nRequest: "+clip(request,500)
     +(diagnostic.isEmpty()?"":"\nPrevious source:\n"+clip(code,1250)+"\nCompiler report:\n"+clip(diagnostic,600))));
   }
   phase("Checking Java with the Android compiler");
   code="package local.luma.starter;\n"+code.replaceFirst("(?m)^\\s*package\\s+[\\w.]+\\s*;","");
   LumaJavaCompiler.Result result=LumaJavaCompiler.compile(api,
    java.util.Collections.singletonMap(MAIN,code),()->Thread.currentThread().isInterrupted());
   check();
   if(result.jar!=null&&hit(code,"public\\s+class\\s+MainActivity\\b")&&hit(code,"\\bonCreate\\s*\\("))
    return "```java\n"+code+"\n```\nJava compilation passed. Use More → Open in editor → Compile Java → Build Android APK.";
   diagnostic=result.jar==null?result.report:"Expected a public MainActivity with an onCreate method.";
  }
  return "The source failed verification after three attempts. Last compiler report:\n"+clip(diagnostic,750)
   +"\n\nLast draft for editing:\n```java\n"+code+"\n```";
 }
 static void write(final MainActivity a,final int i){
  final String[] names={"Summarize","Draft a reply","Make a checklist","Build Android app","Review Android code","Improve Luma"};
  final String[] prompts={"Summarize the following text: ","Draft a reply to: ","Create a checklist for: ",APP,REVIEW,IMPROVE};
  String text=a.input.getText().toString().trim();
  if(!text.isEmpty()){sendTool(a,prompts[i]+text);return;}
  final EditText source=new EditText(a);source.setMinLines(3);source.setMaxLines(6);
  source.setHint(new String[]{"Paste text to summarize","Paste the message you received","Describe the task","Describe a small single-screen app","Paste a Java or Kotlin snippet","Describe a change to Luma"}[i]);
  final AlertDialog dlg=new AlertDialog.Builder(a).setTitle(names[i]).setView(source).setNegativeButton("Cancel",null).setPositiveButton(names[i],null).create();
  dlg.show();dlg.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   String text=source.getText().toString().trim();
   if(text.isEmpty()){source.setError("Enter text first");return;}
   if(text.length()+prompts[i].length()>1600){source.setError("Use fewer than "+(1601-prompts[i].length())+" characters");return;}
   a.input.setText(text);dlg.dismiss();sendTool(a,prompts[i]+text);
  }});
 }
 static void updateInput(MainActivity a){
  Live l=a.live;if(l==null)return;
  boolean idle=!a.working&&a.pendingSteps.isEmpty()&&a.recognizer==null;
  boolean queue=a.working&&l.active!=null&&!l.active.edit&&!a.shared;
  String draft=a.input.getText().toString().trim();
  boolean valid=!draft.isEmpty()&&draft.length()<=1600;
  enable(a.ask,(idle||queue)&&valid);enable(a.edit,idle&&valid);
  if(l.tools!=null)enable(l.tools.getChildAt(2),idle&&draft.isEmpty()&&(a.turns.length()>0||!a.getPreferences(0).getString("focus","").isEmpty()));
  if(l.pages!=null)l.pages.refresh();
  if(idle&&draft.length()>1600)l.status.setText("Too long · "+draft.length()+" / 1600");
  else if(idle&&l.status.getText().toString().startsWith("Too long"))l.status.setText("Ready");
 }
 static boolean speaking(MainActivity a){try{return a.tts!=null&&a.tts.isSpeaking();}catch(RuntimeException e){return false;}}
 static void updateStop(MainActivity a){
  Live l=a.live;
  boolean speaking=speaking(a);
  boolean active=a.working||a.recognizer!=null||!a.pendingSteps.isEmpty()||speaking;
  l.stop.setVisibility(active&&! (a.recognizer!=null)?View.VISIBLE:View.GONE);
  if(l.pages!=null)l.pages.refresh();
  l.stop.setText(a.working?"Stop":speaking?"Stop voice":a.recognizer!=null?"Cancel mic":"Cancel plan");
 }
 static void watchSpeech(final MainActivity a){
  final Live l=a.live;
  if(l.watch!=null)l.status.removeCallbacks(l.watch);
  l.watch=new Runnable(){int tries=0;public void run(){
   if(a.isFinishing()||a.working||l.status.getWindowToken()==null)return;
   updateStop(a);if(speaking(a)||++tries<5)l.status.postDelayed(this,300);
  }};l.status.postDelayed(l.watch,150);
 }
 static void bind(final MainActivity a){
  a.input.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence x,int i,int j,int k){}
   public void onTextChanged(CharSequence x,int i,int j,int k){}
   public void afterTextChanged(Editable x){updateInput(a);}
  });
  a.input.setOnEditorActionListener(new TextView.OnEditorActionListener(){public boolean onEditorAction(TextView v,int id,KeyEvent key){
   if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_SEND)return false;
   if(a.ask!=null&&a.ask.isEnabled())a.ask.performClick();return true;
  }});
  if(a.ask!=null)a.input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
 }
 static Button button(Context a,String s, View.OnClickListener l){
  Button b=new Button(a); b.setAllCaps(false); b.setText(s); b.setTextSize(14); b.setTextColor(0xff78e6ff);
  GradientDrawable d=new GradientDrawable(); d.setColor(0xff132035); d.setCornerRadius(dp(b,14)); style(b);
  b.setMinHeight(dp(b,48)); b.setPadding(dp(b,10),0,dp(b,10),0); b.setOnClickListener(l); LumaHelp.attach(b); return b;
 }
 static Button copy(final TextView text){
  return button(text.getContext(),"Copy",new View.OnClickListener(){public void onClick(View v){
   Context a=v.getContext();
   try{((android.content.ClipboardManager)a.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("Luma",text.getText().toString()));
    if(android.os.Build.VERSION.SDK_INT<33)toast(a,"Copied");}
   catch(RuntimeException e){toast(a,"Could not copy. Select a shorter passage.");}
  }});
 }
 static void scroll(final ScrollView s){
  s.setVerticalScrollBarEnabled(true);s.setScrollbarFadingEnabled(false);
  s.setOnTouchListener(new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){
   int k=e.getActionMasked();
   v.getParent().requestDisallowInterceptTouchEvent(k!=1&&k!=3&&(s.canScrollVertically(1)||s.canScrollVertically(-1)));return false;
  }});
 }
 static TextView label(LinearLayout box,String s,boolean user){
  TextView t=new TextView(box.getContext()); t.setTextColor(user?0xff86e4ff:0xfff3f6ff);
  t.setTextSize(user?15:17);t.setLineSpacing(0,1.13f); t.setText(s); t.setTextIsSelectable(true);
  int p=dp(t,10);t.setPadding(0,p,0,p);
  if(user&&s.startsWith("You   ·   ")){
   t.setText(s.substring("You   ·   ".length()));t.setTextColor(0xffeff8ff);t.setTextSize(16);
   t.setPadding(p+p/2,p,p+p/2,p);GradientDrawable bg=new GradientDrawable();bg.setColor(0xff234039);bg.setCornerRadius(dp(t,18));t.setBackground(bg);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.gravity=Gravity.END;lp.setMarginStart(dp(t,28));lp.setMargins(dp(t,28),p*2,0,p);box.addView(t,lp);
  }else if(s.equals("What can I help with?")){
   t.setGravity(Gravity.CENTER);t.setTextSize(23);t.setPadding(p,p*5,p,p*3);box.addView(t,new LinearLayout.LayoutParams(-1,-2));
  }else box.addView(t,new LinearLayout.LayoutParams(-1,-2));
  return t;
 }
 static void render(final MainActivity a){
  if(a.live!=null&&a.live.pages!=null&&a.live.pages.pill!=null)a.live.pages.pill.setText("Luma  ›  "+title(a));
  final ScrollView s=a.historyScroll;if(s==null)return;
  s.removeAllViews();scroll(s);LinearLayout box=new LinearLayout(a);box.setOrientation(1);
  int p=dp(s,10);box.setPadding(p,p,p,p);s.addView(box);
  String goal=conversationGoal(a.turns);
  if(!goal.isEmpty())label(box,"Goal · "+goal,true);
  String focus=a.getPreferences(0).getString("focus","");
  if(!focus.isEmpty())label(box,"Notes · "+clip(focus,100),true);
  if(a.turns.length()==0&&a.live!=null&&a.live.active==null)label(box,"What can I help with?",false);
  int last=0;
  for(int i=0;i<a.turns.length();i++){
   JSONObject o=a.turns.optJSONObject(i);if(o==null)continue;
   if(o.optBoolean("pending"))continue;
   last=box.getChildCount();label(box,"You   ·   "+showQuestion(o.optString("you")),true);
   if(o.optBoolean("interrupted")){label(box,o.optString("luma"),false);continue;}
   TextView reply=label(box,o.optString("luma"),false);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.gravity=Gravity.START;
   final String q=o.optString("you"),result=o.optString("luma");
   LinearLayout row=new LinearLayout(a);row.addView(copy(reply));
   Button more=button(a,"More…",new View.OnClickListener(){public void onClick(View v){actions(a,q,result);}});
   LinearLayout.LayoutParams space=new LinearLayout.LayoutParams(-2,-2);space.leftMargin=dp(row,8);row.addView(more,space);box.addView(row,lp);
  }
  if(a.live!=null&&a.live.active!=null&&!a.live.sideRunning){
   last=box.getChildCount();label(box,"You   ·   "+showQuestion(a.live.active.question),true);
  }
  final View anchor=box.getChildAt(last);
  if(a.live!=null&&a.live.pages!=null){
   Button side=a.live.pages.sidePanel;
   side.setVisibility(a.live.sideRunning||a.live.sideResult!=null?View.VISIBLE:View.GONE);
   side.setText(a.live.sideRunning?"Side question · working…":"Side question · view reply");
   LinearLayout extra=a.live.pages.extra;detach(extra);box.addView(extra,new LinearLayout.LayoutParams(-1,-2));
  }
  s.post(new Runnable(){public void run(){s.scrollTo(0,anchor==null?0:anchor.getTop());}});
 }
 static String clip(String s,int n){return s.length()<=n?s:s.substring(0,n/2)+" … "+s.substring(s.length()-n/2);}
 static String conversationGoal(JSONArray turns){
  if(turns==null||turns.length()==0)return "";
  JSONObject first=turns.optJSONObject(0);
  if(first==null||first.optBoolean("notesOnly"))return "";
  String saved=first.optString("autoGoal","").trim();
  return saved.isEmpty()?shorten(showQuestion(first.optString("you","")),80):shorten(saved,80);
 }
 static String context(JSONArray turns,String goal){
  String recent="";
  for(int i=turns.length()-1;i>=0&&recent.length()<960;i--){
   JSONObject o=turns.optJSONObject(i);if(o==null||o.optBoolean("interrupted"))continue;
   String pair="User: "+clip(o.optString("you"),145)+"\nLuma: "+clip(o.optString("luma"),320)+"\n";
   if(pair.length()+recent.length()>1100)break;
   recent=pair+recent;
  }
  String first=turns.length()>0&&turns.optJSONObject(0)!=null&&!turns.optJSONObject(0).optBoolean("pending")?turns.optJSONObject(0).optString("you"):"";
  return (goal.isEmpty()?"":"Saved goal and notes: "+clip(goal,350)+"\n")+
   (first.isEmpty()||recent.startsWith("User: "+clip(first,145)+"\n")?"":"Initial request: "+clip(first,130)+"\n")+recent;
 }
 static String answer(MainActivity a,OnDevice model,String question)throws Exception{
  if(!a.shared&&a.getPreferences(0).getBoolean("auto_model",true)){
   boolean wantsCode=coding(question)||hit(question,"\\b(code|coding|programming|debug|compiler|function|script|source code|software|java|python|javascript|kotlin)\\b");
   Model preferred=wantsCode?Model.CODER:Model.FAST;
   if(model.ready(preferred)&&model.selected()!=preferred){
    phase(wantsCode?"Switching to coding model":"Switching to fast model");
    model.select(preferred);
   }
  }
  Job current=running.get();
  if(current!=null&&current.firstMessage){
   phase("Summarizing the conversation goal");
   try{
    String summary=model.infer("Summarize the user's first request as a short goal in one sentence of at most 12 words. Return only the goal.\nRequest: "+clip(showQuestion(question),600));
    check();
    String compact=summary.replaceAll("\\s+"," ").trim();
    if(!compact.isEmpty()&&compact.length()<=160)current.goal=shorten(compact,80);
   }catch(java.util.concurrent.CancellationException cancelled){throw cancelled;}
   catch(Exception unavailable){check();}
  }
  phase("Writing reply");
  if(a.shared)return model.infer("Answer briefly: "+question);
  SharedPreferences prefs=a.getPreferences(0);
  String memory=context(new JSONArray(prefs.getString("conversations","[]")),prefs.getString("focus",""));
  boolean team=prefs.getBoolean("assistTeam",true);
  String rules=remembered(prefs.getString("corrections",null),coding(question)).trim();
  if(!rules.isEmpty())rules="User preferences: "+rules+"\n";
  if(coding(question)||hit(question,"\\b(termux|adb|fastboot|command|debug|code)\\b")){
   try{
    JSONArray commands=new JSONArray(a.getSharedPreferences("luma_termux_commands",0).getString("commands","[]"));
    StringBuilder recentCommands=new StringBuilder();
    for(int i=Math.max(0,commands.length()-5);i<commands.length();i++){
     String command=commands.optString(i).trim();
     if(!command.isEmpty())recentCommands.append("- ").append(clip(command,120)).append('\n');
    }
    if(recentCommands.length()>0)rules+="User-saved command reference:\n"+recentCommands;
   }catch(JSONException ignored){}
  }
  String workflow=prefs.getString("workflow_instruction","").trim();
  if(!workflow.isEmpty())rules+="Workflow instructions: "+clip(workflow,800)+"\n";
  if(coding(question))return develop(model,question,rules+clip(memory,600),team);
  memory=rules+memory;
  String task=memory+"Current request: "+question;
  if(!team)return model.infer("Use the conversation and current request to infer the user's goal. "
   +"If the request suggests using an app or tool, name the next concrete action and any information needed. "
   +"Only claim an action succeeded if a tool result confirms it.\n"+task);
  phase("Planning next steps");
  String plan=model.infer("Planner: identify the next step toward the goal and the user's constraints in two short lines.\n"+task);
  phase("Drafting reply");
  String draft=model.infer("Answer the current request. Follow the plan where relevant.\n"+task+"\nPlan: "+clip(plan,240));
  phase("Reviewing against goal");
  String finalText=model.infer("Reviewer: correct the draft against the goal and current request. Return only the improved answer with one useful next step.\n"+task+"\nDraft: "+clip(draft,650));
  return finalText.trim().isEmpty()?draft:finalText;
 }
 static void section(LinearLayout box,String title){
  TextView t=new TextView(box.getContext());t.setTag("settings-category");t.setText(title);t.setTextSize(18);t.setTextColor(0xff86e4ff);
  t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);t.setPadding(0,dp(t,22),0,dp(t,9));box.addView(t);
 }
 static void setting(LinearLayout box,View v){
  if(v==null)return;
  if(v instanceof Switch)LumaHelp.attach((Switch)v);
  if(v.getParent()!=null)((ViewGroup)v.getParent()).removeView(v);
  int p=dp(v,12);v.setMinimumHeight(dp(v,48));v.setPadding(p,dp(v,7),p,dp(v,7));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(v,6);box.addView(v,lp);
 }
 static void borders(final Window win,final View body,final int side){
  win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  body.setBackgroundColor(0xff111515);int p=dp(body,side),g=dp(body,6);body.setPadding(p,g,p,g);
  if(android.os.Build.VERSION.SDK_INT>=30){
   win.setDecorFitsSystemWindows(false);
   body.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets in){
    android.graphics.Insets edge=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
    int x=dp(v,side),y=dp(v,6);
    v.setPadding(edge.left+x,edge.top+y,edge.right+x,edge.bottom+y);
    return in;
   }});
   body.requestApplyInsets();
  }
 }
 static void detach(View v){
  if(v!=null&&v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);
 }
 static void equal(LinearLayout group,Button b){
  detach(b);b.setMinimumWidth(0);b.setMinWidth(0);b.setPadding(dp(b,5),dp(b,4),dp(b,5),dp(b,4));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);int gap=dp(group,3);lp.setMargins(gap,gap,gap,gap);group.addView(b,lp);
 }
 static void tabs(final MainActivity a){
  final Live l=a.live;
  LinearLayout old=(LinearLayout)a.status.getParent();
  if(a.shared){old.setPadding(0,0,0,0);borders(a.getWindow(),(View)old.getParent(),12);return;}
  l.pages=new Pages(a,old);
  render(a);l.pages.select(true);
 }
 static String title(MainActivity a){
  JSONObject first=a.turns.optJSONObject(0);
  String s=first==null?"":showQuestion(first.optString("you")).replace('\n',' ').trim();
  return s.isEmpty()?"New conversation":clip(s,55);
 }
 static void voice(MainActivity a){
  a.startActivity(new Intent(a,VoicePage.class));
 }
 static void side(final MainActivity a,final String q){
  final OnDevice model=MainActivity.engine;
  if(model==null||!model.ready()){missingModel(a);return;}
  final String ctx=context(a.turns,a.getPreferences(0).getString("focus",""));
  a.live.sideQuestion=q;
  a.live.sideResult=null;
  a.live.sideRunning=true;
  a.input.setText("");
  begin(a,true,q,()->{
   String reply;
   try{reply=model.infer("Answer this side question briefly. Context only: "+clip(ctx,640)+"\nQuestion: "+q);}
   catch(Exception e){reply="Could not answer. Check the local model.";}
   final String result=reply;
   deliver(a,()->{
    a.working=false;
    a.live.sideRunning=false;
    a.live.sideResult=result;
    render(a);
    if(a.live.pages!=null)a.live.pages.bottom();
   });
  });
 }
 static void showSide(MainActivity a){
  Live live=a.live;
  String result=live.sideResult;
  if(result==null){toast(a,"The side question is still running");return;}
  ScrollView scroll=new ScrollView(a);
  LinearLayout body=NativeUi.column(a);
  int padding=dp(body,16);
  body.setPadding(padding,0,padding,padding);
  TextView answer=label(body,result,false);
  answer.setTextIsSelectable(true);
  scroll.addView(body);
  new AlertDialog.Builder(a).setTitle(clip(live.sideQuestion,70)).setView(scroll)
   .setNegativeButton("Close",null)
   .setNeutralButton("Copy",(dialog,which)->NativeUi.copy(a,"Luma side reply",result))
   .setPositiveButton("Dismiss",(dialog,which)->{
    live.sideQuestion=null;live.sideResult=null;render(a);
   }).show();
 }
 static long nextTime(String hhmm,long now){
  if(!hhmm.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]"))throw new IllegalArgumentException();
  java.util.Calendar c=java.util.Calendar.getInstance();c.setTimeInMillis(now);
  c.set(11,Integer.parseInt(hhmm.substring(0,2)));c.set(12,Integer.parseInt(hhmm.substring(3)));c.set(13,0);c.set(14,0);
  if(c.getTimeInMillis()<=now)c.add(5,1);return c.getTimeInMillis();
 }
 static PendingIntent alarm(Context a,String id){
  return PendingIntent.getBroadcast(a,0,new Intent(a,Reminder.class).setAction(id),PendingIntent.FLAG_IMMUTABLE);
 }
 static boolean command(MainActivity a,String s){
  if(a.shared)return false;
  if(s.equals("/btw")||s.startsWith("/btw ")){
   String q=s.substring(4).trim();if(q.isEmpty())a.input.setError("/btw your question");else side(a,q);return true;
  }
  if(!s.equals("/schedule")&&!s.startsWith("/schedule "))return false;
  if(alertState(a)!=0){toast(a,"Enable notifications to schedule reminders");alertSettings(a);return true;}
  try{
   String[] v=s.trim().split("\\s+",3);if(v.length!=3)throw new IllegalArgumentException();
   long when=nextTime(v[1],System.currentTimeMillis());String id=java.util.UUID.randomUUID().toString();
   JSONObject entry=new JSONObject().put("time",when).put("chat",title(a)).put("body",v[2]);
   Reminder.saveAndSchedule(a,id,entry);
   a.input.setText("");toast(a,"Local reminder · "+new java.util.Date(when).toString());
  }catch(Exception e){a.input.setError("Use /schedule 09:30 Standup");}return true;
 }
 static void reminders(final MainActivity a){
  final SharedPreferences store=a.getSharedPreferences("reminders",0);
  final String[] ids=store.getAll().keySet().toArray(new String[0]);String[] labels=new String[ids.length];
  for(int i=0;i<ids.length;i++)try{JSONObject item=new JSONObject(store.getString(ids[i],"{}"));labels[i]=item.optString("chat")+" · "+new java.util.Date(item.optLong("time"))+"\n"+item.optString("body");}catch(Exception e){labels[i]="Unavailable";}
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("Scheduled reminders").setNegativeButton("Close",null);
  if(ids.length==0)b.setMessage("Use /schedule 09:30 Standup for the next local occurrence. Android may delay delivery. Upcoming reminders are restored after the phone is unlocked following a restart.");
  else b.setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,final int i){
   new AlertDialog.Builder(a).setTitle("Cancel reminder?").setNegativeButton("Keep",null).setPositiveButton("Cancel reminder",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){((AlarmManager)a.getSystemService("alarm")).cancel(alarm(a,ids[i]));store.edit().remove(ids[i]).apply();}}).show();
  }});b.show();
 }
 static void usb(final MainActivity a){usb((Activity)a);}
 static void usb(final Activity a){
  final android.hardware.usb.UsbManager usb=(android.hardware.usb.UsbManager)a.getSystemService(Context.USB_SERVICE);
  if(usb==null||!a.getPackageManager().hasSystemFeature("android.hardware.usb.host")){toast(a,"USB host mode unavailable on this device");return;}
  final android.hardware.usb.UsbDevice[] devices=usb.getDeviceList().values().toArray(new android.hardware.usb.UsbDevice[0]);
  String[] titles=new String[devices.length];
  for(int i=0;i<devices.length;i++){android.hardware.usb.UsbDevice u=devices[i];titles[i]=(u.getProductName()==null?"USB device":u.getProductName())+"  ·  "+u.getVendorId()+"/"+u.getProductId()+(usb.hasPermission(u)?"  ·  Allowed":"");}
  AlertDialog.Builder list=new AlertDialog.Builder(a).setTitle("USB & OTG").setNegativeButton("Close",null).setPositiveButton("Refresh",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){usb(a);}});
  if(devices.length==0)list.setMessage("Connect a USB device with a data cable or OTG adapter, then refresh.");
  else list.setItems(titles,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dlg,int index){
   final android.hardware.usb.UsbDevice u=devices[index];StringBuilder info=new StringBuilder(u.getDeviceName());
   for(int j=0;j<u.getInterfaceCount();j++){android.hardware.usb.UsbInterface f=u.getInterface(j);info.append("\nInterface ").append(j).append(" · class ").append(f.getInterfaceClass()).append(" · ").append(f.getEndpointCount()).append(" endpoints");}
   AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle("USB details").setMessage(info.toString()+"\n\nInspection only. Android controls device access.").setNegativeButton("Close",null);
   if(!usb.hasPermission(u))b.setPositiveButton("Request access",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
    try{usb.requestPermission(u,PendingIntent.getBroadcast(a,u.getDeviceId(),new Intent(a,Reminder.class).setAction("USB_ACCESS"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}catch(Exception ex){toast(a,"Reconnect the device and try again");}
   }});
   b.show();
  }});
  list.show();
 }
 static void vision(Context a){
  try{a.startActivity(new Intent(a,Vision.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
  catch(RuntimeException e){toast(a,"Could not open vision");}
 }
 static void console(final Context a){SettingsHome.openEmulator(a);}
 static class Pages {
  final MainActivity a; final Live live;
  final LinearLayout root,chat,homeBody,extra,nav,compose;
  final ScrollView home;
  final Button homeTab,chatTab,more,newChat;
  final View line;
  Button sidePanel;
  LinearLayout identity;
  Button pill;LinearLayout rail;
  void layout(){
   final SharedPreferences pref=a.getPreferences(0);
   rail=new LinearLayout(a);rail.setOrientation(1);
   GradientDrawable sidebar=new GradientDrawable();
   sidebar.setColor(0xff1b2221);sidebar.setCornerRadius(dp(nav,18));
   rail.setBackground(sidebar);rail.setPadding(0,dp(nav,5),0,dp(nav,5));
   LinearLayout body=new LinearLayout(a);detach(chat);body.addView(rail,new LinearLayout.LayoutParams(dp(nav,49),-1));
   body.addView(chat,new LinearLayout.LayoutParams(0,-1,1));root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
   shell=body;
   String[] icons={"⌂","＋","☷","▤","‹"},desc={"Home","New conversation","Previous chats","Projects","Hide sidebar"};
   for(int i=0;i<icons.length;i++){final int id=i;Button item=button(a,icons[i],new View.OnClickListener(){public void onClick(View v){
    if(id==0)select(false);if(id==1)choose(a,true);if(id==2)choose(a,false);if(id==3)ChatProjects.open(a);if(id==4)dock(false);
   }});item.setContentDescription(desc[i]);LumaHelp.named(item,desc[i]);item.setMinimumWidth(0);item.setMinWidth(0);item.setTextSize(18);item.setTextColor(0xff9fb2c6);item.setBackgroundColor(0);rail.addView(item,new LinearLayout.LayoutParams(-1,dp(nav,50)));}
   rail.setVisibility(pref.getBoolean("dock",true)?0:8);
   ImageButton face=new ImageButton(a);face.setImageResource(a.getResources().getIdentifier("luma","drawable",a.getPackageName()));face.setScaleType(ImageView.ScaleType.FIT_CENTER);
   face.setBackgroundColor(0);face.setContentDescription("Luma panel");face.setOnClickListener(new View.OnClickListener(){public void onClick(View v){menu();}});
   identity=new LinearLayout(a);
   identity.setGravity(Gravity.CENTER_VERTICAL);
   GradientDrawable identityBackground=new GradientDrawable();
   identityBackground.setCornerRadius(dp(nav,25));identityBackground.setColor(0xff283432);
   identity.setBackground(identityBackground);
   nav.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
   identity.addView(face,new LinearLayout.LayoutParams(dp(nav,48),dp(nav,48)));avatar=face;
   pill=button(a,"Luma",new View.OnClickListener(){public void onClick(View v){
    new AlertDialog.Builder(a).setTitle(title(a)).setItems(new String[]{"Conversations","Archive current chat","New conversation","Projects"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
     if(i==0)choose(a,false);else if(i==2)choose(a,true);else if(i==3)ChatProjects.open(a);else if(a.working)toast(a,"Stop the current request first");else if(a.turns.length()==0)toast(a,"No messages to archive");else choose(a,true);
    }}).show();
   }});pill.setSingleLine();pill.setEllipsize(TextUtils.TruncateAt.END);pill.setGravity(Gravity.CENTER_VERTICAL);pill.setBackgroundColor(0);pill.setTextColor(0xffe9f4f0);equal(identity,pill);
   Button modes=button(a,"Modes",v->SpecialModes.open(a));
   modes.setMinWidth(0);modes.setMinimumWidth(0);
   nav.addView(modes,new LinearLayout.LayoutParams(-2,-2));
   GradientDrawable bg=new GradientDrawable();bg.setColor(0xff161c1b);bg.setCornerRadius(dp(nav,24));nav.setBackground(bg);
   nav.setTranslationY(-dp(nav,60));nav.animate().translationY(0).setDuration(230).start();
  }
  View avatar,shell;
  void dock(boolean show){a.getPreferences(0).edit().putBoolean("dock",show).apply();rail.setVisibility(show?0:8);}
  void shortcuts(){
   LumaHelp.showOptions(new AlertDialog.Builder(a).setTitle("Composer").setItems(new String[]{"Tools","Paste","Talk","Side question · /btw","Reminder · /schedule","Scheduled reminders","Emulator console","Voice settings","Show & Tell","Nearby Luma","Research & fixes"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
    if(i==0)live.tools.getChildAt(0).performClick();
    if(i==1)a.input.onTextContextMenuItem(android.R.id.paste);
    if(i==2)a.talk.performClick();
    if(i==3||i==4){if(a.input.length()>1580){toast(a,"Shorten the draft first");return;}a.input.getText().insert(0,i==3?"/btw ":"/schedule 09:00 ");a.input.requestFocus();if(i==4)a.input.setSelection(10,15);else a.input.setSelection(a.input.length());}
    if(i==5)reminders(a);if(i==6)console(a);if(i==7)voice(a);if(i==8)vision(a);if(i==9)Nearby.show(a);if(i==10)IssueResearch.open(a,"");
   }}));
  }
  Pages(final MainActivity owner,LinearLayout old){
   a=owner;live=a.live;
   View header=old.getChildAt(0);
   LinearLayout bar=(LinearLayout)live.previous.getParent();newChat=(Button)bar.getChildAt(0);
   line=(View)live.status.getParent();
   final View pane=(View)a.output.getParent();
   View copyOut=old.getChildAt(old.indexOfChild(pane)+1);
   detach(a.talk);detach(a.ask);old.removeAllViews();
   root=new LinearLayout(a);root.setOrientation(1);
   nav=new LinearLayout(a);nav.setGravity(Gravity.CENTER_VERTICAL);root.addView(nav);
   homeTab=button(a,"Home",new View.OnClickListener(){public void onClick(View v){select(false);}});
   chatTab=button(a,"Chat",new View.OnClickListener(){public void onClick(View v){select(true);}});
   equal(nav,homeTab);equal(nav,chatTab);
   more=button(a,"•••",new View.OnClickListener(){public void onClick(View v){menu();}});
   more.setMinWidth(0);more.setMinimumWidth(0);more.setContentDescription("Chat actions");nav.addView(more,new LinearLayout.LayoutParams(dp(more,52),-2));
   home=new ScrollView(a);homeBody=new LinearLayout(a);homeBody.setOrientation(1);int g=dp(nav,8);
   homeBody.setPadding(g,g,g,g*3);home.addView(homeBody);
   root.addView(home,new LinearLayout.LayoutParams(-1,0,1));
   LinearLayout head=(LinearLayout)header;
   TextView logo=(TextView)head.getChildAt(0);logo.setTextSize(23);logo.setGravity(Gravity.CENTER_VERTICAL);
   View ide=head.getChildAt(1);detach(ide);detach(live.settings);
   homeBody.addView(head,new LinearLayout.LayoutParams(-1,-2));
   homeBody.addView(a.status,new LinearLayout.LayoutParams(-1,-2));
   section(homeBody,"Conversations");
   setting(homeBody,button(a,"Return to chat",new View.OnClickListener(){public void onClick(View v){select(true);}}));
   homeBody.addView(bar,new LinearLayout.LayoutParams(-1,-2));
   setting(homeBody,button(a,"Projects",v->ChatProjects.open(a)));
   section(homeBody,"Workspace");
   setting(homeBody,ide);((Button)ide).setText("Coding workspace");
   setting(homeBody,button(a,"Saved replies",v->SavedReplies.open(a)));
   setting(homeBody,button(a,"Modes",v->SpecialModes.open(a)));
   setting(homeBody,button(a,"Research & fixes",v->IssueResearch.open(a,"")));
   for(int i=0;i<3;i++){
    final Button original=(Button)live.tools.getChildAt(i);
    final Button proxy=button(a,new String[]{"Tools","Chat goal & notes","Continue conversation"}[i],new View.OnClickListener(){public void onClick(View v){if(original.isEnabled()){select(true);original.performClick();}}});
    shortcuts[i]=proxy;setting(homeBody,proxy);
   }
   section(homeBody,"Preferences");setting(homeBody,live.settings);
   chat=new LinearLayout(a);chat.setOrientation(1);root.addView(chat,new LinearLayout.LayoutParams(-1,0,1));
   a.historyScroll.setBackgroundColor(0xff111515);a.historyScroll.setPadding(0,0,0,0);
   chat.addView(a.historyScroll,new LinearLayout.LayoutParams(-1,0,1));
   extra=new LinearLayout(a);extra.setOrientation(1);
   sidePanel=button(a,"Side question",v->showSide(a));extra.addView(sidePanel);sidePanel.setVisibility(View.GONE);
   extra.addView(pane,new LinearLayout.LayoutParams(-1,-2));extra.addView(copyOut,new LinearLayout.LayoutParams(-2,-2));
   extra.addView(a.nextStep,new LinearLayout.LayoutParams(-1,-2));
   extra.addView(live.rows,new LinearLayout.LayoutParams(-1,-2));
   chat.addView(line,new LinearLayout.LayoutParams(-1,-2));
   live.status.setMaxLines(3);live.status.setEllipsize(TextUtils.TruncateAt.END);
   compose=new LinearLayout(a);compose.setOrientation(1);
   GradientDrawable border=new GradientDrawable();border.setColor(0xff242d2b);border.setStroke(dp(nav,1),0xff445b55);border.setCornerRadius(dp(nav,21));compose.setBackground(border);
   compose.setPadding(g,g/2,g,g/2);
   a.input.setBackground(null);a.input.setPadding(g,g,g,g);
   a.input.setSingleLine(false);
   a.input.setMinLines(1);
   a.input.setMaxLines(4);
   a.input.setMinHeight(dp(nav,48));a.input.setTextSize(16);a.input.setGravity(Gravity.TOP|Gravity.START);
   a.input.setHint("Message Luma");a.input.setVerticalScrollBarEnabled(true);
   compose.addView(a.input,new LinearLayout.LayoutParams(-1,-2));
   final LinearLayout actions=new LinearLayout(a);
   Button plus=button(a,"+",new View.OnClickListener(){public void onClick(View v){shortcuts();}});
   plus.setTextSize(22);toolsShortcut=plus;plus.setContentDescription("Open tools");plus.setMinimumWidth(0);plus.setMinWidth(0);
   actions.addView(plus,new LinearLayout.LayoutParams(dp(nav,48),-2));
   equal(actions,a.talk);equal(actions,a.ask);
   GradientDrawable sendBackground=new GradientDrawable();
   sendBackground.setColor(0xff8fdfba);sendBackground.setCornerRadius(dp(nav,17));
   a.ask.setBackground(sendBackground);a.ask.setTextColor(0xff102720);
   compose.addView(actions);
   chat.addView(compose,new LinearLayout.LayoutParams(-1,-2));
   a.input.setOnFocusChangeListener(new View.OnFocusChangeListener(){public void onFocusChange(View v,boolean focus){
    ((GradientDrawable)compose.getBackground()).setStroke(dp(v,focus?2:1),focus?0xff8dd8bb:0xff445b55);
   }});
   a.historyScroll.setOnTouchListener(null);
   a.historyScroll.setScrollbarFadingEnabled(true);
   a.output.addTextChangedListener(new TextWatcher(){
    public void afterTextChanged(Editable text){if(text.length()>0)bottom();}
    public void beforeTextChanged(CharSequence s,int i,int j,int k){}
    public void onTextChanged(CharSequence s,int i,int j,int k){}
   });
   chat.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){public void onLayoutChange(View v,int left,int top,int right,int bottom,int ol,int ot,int or,int ob){
    int usable=bottom-top-v.getPaddingTop()-v.getPaddingBottom();
    if(usable<=0)return;
    final boolean compact=usable<dp(v,290)&&right-left>=dp(v,410);
    int limit=usable<dp(v,280)?1:3;if(live.status.getMaxLines()!=limit)live.status.setMaxLines(limit);
    if((compose.getOrientation()==0)!=compact){
     compose.setOrientation(compact?0:1);
     compose.setGravity(Gravity.CENTER_VERTICAL);
     a.input.setLayoutParams(compact?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2));
     actions.setLayoutParams(new LinearLayout.LayoutParams(compact?dp(v,228):-1,-2));
    }
   }});
   a.voiceStatus.addTextChangedListener(new TextWatcher(){
    public void afterTextChanged(Editable t){if(t.length()>0&&a.recognizer==null&&!a.working)toast(a,t.toString());}
    public void beforeTextChanged(CharSequence t,int i,int j,int k){}
    public void onTextChanged(CharSequence t,int i,int j,int k){}
   });
   layout();a.setContentView(root);borders(a.getWindow(),root,8);
  }
  Button toolsShortcut; final Button[] shortcuts=new Button[3];
  void bottom(){a.historyScroll.post(new Runnable(){public void run(){a.historyScroll.scrollTo(0,extra.getBottom());}});}
  void select(boolean show){
   home.setVisibility(show?8:0);shell.setVisibility(show?0:8);more.setVisibility(8);homeTab.setVisibility(8);chatTab.setVisibility(show?8:0);identity.setVisibility(show?0:8);
   homeTab.setSelected(!show);chatTab.setSelected(show);style(homeTab,!show);style(chatTab,show);
   homeTab.setTextColor(show?0xffdeebff:0xff09131c);chatTab.setTextColor(show?0xff09131c:0xffdeebff);
   if(!show){a.input.clearFocus();((android.view.inputmethod.InputMethodManager)a.getSystemService("input_method")).hideSoftInputFromWindow(root.getWindowToken(),0);}
   refresh();
  }
  void refresh(){
   pill.setText("Luma  ›  "+title(a));
   for(int i=0;i<3;i++)enable(shortcuts[i],live.tools.getChildAt(i).isEnabled());
   enable(toolsShortcut,live.tools.getChildAt(0).isEnabled());
   line.setVisibility(a.working||live.stop.getVisibility()==0||a.recognizer!=null||!a.pendingSteps.isEmpty()||a.input.length()>1600?0:8);
  }
  void menu(){
   final Dialog sheet=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
   ScrollView scroll=new ScrollView(a);LinearLayout list=new LinearLayout(a);list.setOrientation(1);scroll.addView(list);
   int p=dp(list,14);list.setPadding(p,p,p,p);list.setBackground(NativeUi.fill(list,0xff232c2a,22));
   Button[] items={newChat,live.previous,(Button)live.tools.getChildAt(1),(Button)live.tools.getChildAt(2),a.edit,live.settings};
   String[] names={"New chat","Previous chats","Chat goal & notes","Continue conversation","Polish text","Settings"};
   for(int i=0;i<items.length;i++){
    final Button source=items[i];
    Button b=button(a,names[i],new View.OnClickListener(){public void onClick(View v){sheet.dismiss();if(source.isEnabled())source.performClick();}});
    enable(b,source.isEnabled());setting(list,b);
   }
   setting(list,button(a,"Research & fixes",v->{sheet.dismiss();IssueResearch.open(a,"");}));
   setting(list,button(a,"Help & FAQs",v->{sheet.dismiss();LumaHelp.open(a);}));
   setting(list,button(a,"Projects",v->{sheet.dismiss();ChatProjects.open(a);}));
   setting(list,button(a,"Saved replies",v->{sheet.dismiss();SavedReplies.open(a);}));
   setting(list,button(a,"Home",new View.OnClickListener(){public void onClick(View v){sheet.dismiss();select(false);}}));
   setting(list,button(a,rail.getVisibility()==0?"Focus · hide sidebar":"Dock sidebar",new View.OnClickListener(){public void onClick(View v){sheet.dismiss();dock(rail.getVisibility()!=0);}}));
   setting(list,button(a,"Emulator console",new View.OnClickListener(){public void onClick(View v){sheet.dismiss();console(a);}}));
   setting(list,button(a,"Remembered corrections",new View.OnClickListener(){public void onClick(View v){sheet.dismiss();rules(a);}}));
   sheet.setContentView(scroll);sheet.show();sheet.getWindow().setGravity(Gravity.START|Gravity.CENTER_VERTICAL);sheet.getWindow().setLayout((int)(root.getWidth()*.85f),-2);
   scroll.setTranslationX(-root.getWidth());scroll.animate().translationX(0).setDuration(200).start();
  }
 }
 static final String REPLIES="luma_replies";
 static final String POST="android.permission.POST_NOTIFICATIONS";
 static NotificationManager manager(MainActivity a){return (NotificationManager)a.getSystemService(Context.NOTIFICATION_SERVICE);}
 static int alertState(MainActivity a){
  NotificationManager m=manager(a);
  if(!m.areNotificationsEnabled())return 1;
  NotificationChannel c=m.getNotificationChannel(REPLIES);
  if(c==null||c.getImportance()==NotificationManager.IMPORTANCE_NONE)return 2;
  return 0;
 }
 static void alertRefresh(MainActivity a){
  if(a.live==null||a.live.alertInfo==null)return;
  int state=alertState(a);
  a.live.alertInfo.setText(state==1?"Android has notifications off for Luma.":state==2?"Reply notifications are blocked.":"Notifications enabled. Luma can alert you when a reply finishes in the background.");
  a.live.alertButton.setText(state==1?"Enable notifications":state==2?"Enable reply alerts":"Android notification settings");
  enable(a.live.testAlert,state==0);
 }
 static void alertSettings(MainActivity a){
  int state=alertState(a);
  if(state==1&&android.os.Build.VERSION.SDK_INT>=33&&a.checkSelfPermission(POST)!=0&&(!a.getPreferences(0).getBoolean("askedAlerts",false)||a.shouldShowRequestPermissionRationale(POST))){
   a.getPreferences(0).edit().putBoolean("askedAlerts",true).apply();a.requestPermissions(new String[]{POST},733);return;
  }
  try{
   Intent i=new Intent(state==2?android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS:android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
   i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,a.getPackageName());
   if(state==2)i.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,REPLIES);
   a.startActivity(i);
  }catch(RuntimeException e){manageMic(a);}
 }
 static void alertVisibility(MainActivity a,boolean hidden){
  if(a.live==null)return;
  a.live.background=hidden;
  if(!hidden){FloatHandoff.resumed(a);PortableModels.prepare(a);}
  if(!hidden&&!a.shared){manager(a).cancel(734);alertRefresh(a);}
 }
 static void alertFocus(MainActivity a,boolean focus){
  if(!focus||a.shared||a.live==null||a.isFinishing())return;
  alertRefresh(a);
  if(android.os.Build.VERSION.SDK_INT>=33&&!a.getPreferences(0).getBoolean("askedAlerts",false)){
   if(a.checkSelfPermission(POST)!=0)alertSettings(a);
   else a.getPreferences(0).edit().putBoolean("askedAlerts",true).apply();
  }
 }
 static void alert(MainActivity a,boolean test){
  if(alertState(a)!=0){if(test)alertSettings(a);return;}
  Intent open=new Intent(a,MainActivity.class).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  PendingIntent tap=PendingIntent.getActivity(a,70,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Notification n=new Notification.Builder(a,REPLIES).setSmallIcon(android.R.drawable.stat_notify_chat).setColor(0xff148ca6).setContentTitle(test?"Luma test notification":"Your Luma reply is ready").setContentText(test?"Notifications are working.":"Tap to open Luma.").setContentIntent(tap).setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build();
  try{manager(a).notify(test?735:734,n);if(test)toast(a,"Test sent. Check the notification panel.");}catch(SecurityException e){alertRefresh(a);}
 }
 static void alerts(final MainActivity a,LinearLayout panel){
  NotificationChannel channel=new NotificationChannel(REPLIES,"Chat replies",NotificationManager.IMPORTANCE_DEFAULT);
  channel.setDescription("Reply alerts and scheduled reminders.");manager(a).createNotificationChannel(channel);
  section(panel,"Notifications");
  a.live.alertInfo=label(panel,"",false);
  setting(panel,a.live.alertButton=button(a,"Notification settings",new View.OnClickListener(){public void onClick(View v){alertSettings(a);}}));
  setting(panel,a.live.testAlert=button(a,"Send test notification",new View.OnClickListener(){public void onClick(View v){alert(a,true);}}));
  alertRefresh(a);
 }
 static void settings(final MainActivity a){
  final LinearLayout panel=a.settingsPanel;
  LinearLayout root=(LinearLayout)panel.getParent();
  Button open=(Button)root.getChildAt(root.indexOfChild(panel)-1);
  root.removeView(panel);root.removeView(open);
  TextView brand=(TextView)root.getChildAt(0);root.removeView(brand);
  LinearLayout header=new LinearLayout(a);header.setGravity(Gravity.CENTER_VERTICAL);
  header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));open.setText("Settings");header.addView(open,new LinearLayout.LayoutParams(-2,-2));
  Button ideButton=button(a,"IDE",new View.OnClickListener(){public void onClick(View v){ide(a,null);}});ideButton.setMinWidth(0);ideButton.setMinimumWidth(0);ideButton.setContentDescription("Open coding workspace");LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(-2,-2);gap.rightMargin=dp(header,6);header.addView(ideButton,1,gap);
  root.addView(header,0,new LinearLayout.LayoutParams(-1,-2));a.live.settings=open;
  View[] items=new View[panel.getChildCount()];
  for(int i=0;i<items.length;i++)items[i]=panel.getChildAt(i);
  panel.removeAllViews();panel.setVisibility(View.VISIBLE);
  int p=dp(panel,20);panel.setPadding(p,0,p,dp(panel,56));
  if(!a.shared)alerts(a,panel);
  storage(a,panel);
  section(panel,"Model & downloads");
  a.live.modelState=label(panel,"",false);a.live.download=(Button)items[1];
  a.status.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int x,int y,int z){}
   public void onTextChanged(CharSequence t,int x,int y,int z){}
   public void afterTextChanged(Editable text){refreshPanel(a);}
  });
  setting(panel,a.modelButton);setting(panel,items[0]);setting(panel,items[1]);setting(panel,items[2]);
  if(a.speak!=null){section(panel,"Voice");setting(panel,button(a,"Voice settings",new View.OnClickListener(){public void onClick(View v){voice(a);}}));setting(panel,a.speak);}
  if(!a.shared){
   section(panel,"Assistant & agents");
   Switch team=new Switch(a);team.setTextColor(0xfff3f6ff);team.setText("Planner + Reviewer");
   team.setChecked(a.getPreferences(0).getBoolean("assistTeam",true));
   team.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
    public void onCheckedChanged(CompoundButton v,boolean checked){a.getPreferences(0).edit().putBoolean("assistTeam",checked).apply();}
   });
   setting(panel,team);
   TextView hint=new TextView(a);hint.setTextColor(0xffb3c4dd);hint.setTextSize(14);
   hint.setText("Applies to all chats. Planning and review add two local model passes per reply.");hint.setPadding(0,0,0,dp(hint,12));panel.addView(hint);
   setting(panel,items[6]);section(panel,"Device shortcuts");setting(panel,button(a,"Nearby Luma",v->Nearby.show(a)));setting(panel,button(a,"Live vision",v->vision(a)));setting(panel,button(a,"USB & OTG",new View.OnClickListener(){public void onClick(View v){usb(a);}}));setting(panel,button(a,"Emulator console",new View.OnClickListener(){public void onClick(View v){console(a);}}));setting(panel,items[3]);setting(panel,items[4]);
   section(panel,"Chat data");setting(panel,items[5]);((Button)items[5]).setTextColor(0xffffb6bc);
  }
  open.setOnClickListener(v->{
   ((android.view.inputmethod.InputMethodManager)a.getSystemService("input_method")).hideSoftInputFromWindow(a.input.getWindowToken(),0);
   SettingsHome.open(a,panel);
  });
 }
 static void workspace(final MainActivity a){
  final SharedPreferences prefs=a.getPreferences(0);
  LinearLayout box=new LinearLayout(a);box.setOrientation(1);int p=dp(box,20);box.setPadding(p,p,p,0);
  final EditText notes=new EditText(a);notes.setHint("Goal, decisions and next steps");notes.setMinLines(3);notes.setMaxLines(6);
  notes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(350)});notes.setText(prefs.getString("focus",""));box.addView(notes);
  TextView info=new TextView(a);info.setText("Notes stay with this chat on this phone.");box.addView(info);
  new AlertDialog.Builder(a).setTitle("Workspace").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface d,int n){
    prefs.edit().putString("focus",notes.getText().toString().trim()).apply();
    render(a);updateInput(a);toast(a,"Workspace saved");
   }}).show();
 }
 static String address(String raw)throws Exception{
  java.net.URI u=new java.net.URI(raw.trim());
  if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getRawUserInfo()!=null||u.getPort()>65535||u.getPort()==0)throw new IllegalArgumentException();
  return u.toASCIIString();
 }
 static String filename(String raw)throws Exception{
  String path=new java.net.URI(address(raw)).getPath();
  String file=path.substring(path.lastIndexOf('/')+1).replaceAll("[^a-zA-Z0-9._-]","_").replaceFirst("^\\.+","");
  if(file.isEmpty())file="download";
  if(file.length()>110)file=file.substring(file.length()-110);
  return file;
 }
 static String searchUrl(int which,String text)throws Exception{
  String q=java.net.URLEncoder.encode(text,"UTF-8");
  switch(which){
   case 0:return "https://api.stackexchange.com/2.3/search/advanced?site=stackoverflow&q="+q+"&pagesize=8&filter=withbody&sort=relevance";
   case 1:return "https://www.reddit.com/search/?q="+q;
   case 2:return "https://www.google.com/search?q=site%3Axdaforums.com+"+q;
   case 3:return "https://github.com/search?type=discussions&q="+q;
   default:return address(text);
  }
 }
 static void browse(MainActivity a,String url){LumaBrowser.open(a,url);}
 static void downloads(Activity a){
  try{a.startActivity(new Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS));}
  catch(Exception ex){toast(a,"Open My Files → Downloads");}
 }
 static String[] archiveUrl(String input,String ref){
  String s=input.trim().replaceFirst("/$","").replaceFirst("[.]git$","");
  if(s.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+"))s="https://github.com/"+s;
  if(!s.matches("https://(github.com|gitlab.com|codeberg.org)/[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)+"))throw new IllegalArgumentException();
  String host=s.split("/")[2], repo=s.substring(9+host.length());
  boolean lab=host.equals("gitlab.com");
  if(!lab&&!host.equals("github.com")&&!host.equals("codeberg.org"))throw new IllegalArgumentException();
  if(!lab&&repo.split("/").length!=2)throw new IllegalArgumentException();
  ref=ref.trim();if(ref.isEmpty())ref="HEAD";
  if(!ref.matches("[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*")||ref.contains(".."))throw new IllegalArgumentException();
  for(String item:(repo+"/"+ref).split("/"))if(item.equals(".")||item.equals("..")||item.equals("-"))throw new IllegalArgumentException();
  String name=repo.substring(repo.lastIndexOf('/')+1);
  String url=lab?s+"/-/archive/"+ref+"/"+name+"-"+ref.replace('/','-')+".zip":host.equals("github.com")?"https://codeload.github.com/"+repo+"/zip/"+ref:s+"/archive/"+ref+".zip";
  return new String[]{url,repo.replace('/','-')+"-"+ref.replace('/','-')+".zip"};
 }
 static void repositories(final MainActivity a){
  LinearLayout box=new LinearLayout(a);box.setOrientation(1);int p=dp(box,18);box.setPadding(p,p,p,p);
  final EditText repo=Github.field(box,"https://github.com/owner/repo","");
  final EditText ref=Github.field(box,"Branch, tag or commit (optional)","");
  final AlertDialog d=new AlertDialog.Builder(a).setTitle("Download repository").setMessage("Paste a public GitHub, GitLab.com or Codeberg repository URL. For GitHub, owner/repo also works. Leave the branch blank for the default.\n\nUse Extract ZIP in the IDE for small projects.").setView(box).setNegativeButton("Cancel",null).setNeutralButton("Downloads",new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int i){downloads(a);}}).setPositiveButton("Review",null).show();
  d.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
   try{String[] pair=archiveUrl(repo.getText().toString(),ref.getText().toString());download(a,pair[0],stamp()+"-"+safe(pair[1]));d.dismiss();}
   catch(Exception e){repo.setError("Check the repository root URL and revision. Use HTTPS without credentials or query parameters.");}
  }});
 }
 static void download(final MainActivity a,final String url)throws Exception{
  download(a,url,stamp()+"-"+safe(filename(url)));
 }
 static void download(final MainActivity a,final String url,final String file)throws Exception{
  downloadToLuma(a,url,file);
 }
 static void downloadToLuma(final Activity a,final String url,final String file)throws Exception{
  new AlertDialog.Builder(a).setTitle("Save to Download/Luma?").setMessage(file+"\n\nSource: "+new java.net.URI(url).getHost()+"\n"+url+"\n\nOnly download files you trust. Android may follow redirects.").setNegativeButton("Cancel",null).setPositiveButton("Download",new DialogInterface.OnClickListener(){
   public void onClick(DialogInterface d,int n){
    try{
     android.app.DownloadManager.Request req=new android.app.DownloadManager.Request(android.net.Uri.parse(url));
     req.setTitle(file);req.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
     req.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,"Luma/"+file);
     long id=((android.app.DownloadManager)a.getSystemService("download")).enqueue(req);
     if(id<0)throw new IllegalStateException();
     new AlertDialog.Builder(a).setTitle("Download queued").setMessage(file+"\nCheck Android Downloads for progress or cancellation.").setNegativeButton("Close",null).setPositiveButton("Downloads",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){downloads(a);}}).show();
    }catch(Exception e){toast(a,"Could not queue download. Try opening the link in your browser.");}
   }
  }).show();
 }
 static JSONArray fetch(String url)throws Exception{
  java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(url).openConnection();
  c.setConnectTimeout(9000);c.setReadTimeout(13000);c.setInstanceFollowRedirects(false);
  try{
   if(c.getResponseCode()!=200)throw new java.io.IOException();
   java.io.InputStream in=c.getInputStream();
   if("gzip".equalsIgnoreCase(c.getContentEncoding()))in=new java.util.zip.GZIPInputStream(in);
   java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();byte[] chunk=new byte[8192];int n;
   try{while((n=in.read(chunk))!=-1){if(buf.size()+n>1500000)throw new java.io.IOException();buf.write(chunk,0,n);}}finally{in.close();}
   return new JSONObject(buf.toString("UTF-8")).getJSONArray("items");
  }finally{c.disconnect();}
 }
 static String plain(String html){return android.text.Html.fromHtml(html).toString().trim();}
 static void postView(final MainActivity a,final JSONObject post,final boolean answer){
  final String url=answer?"https://stackoverflow.com/a/"+post.optLong("answer_id"):post.optString("link");
  String heading=answer?"Answer · score "+post.optInt("score"):plain(post.optString("title"));
  String author=post.optJSONObject("owner")==null?"Unknown":plain(post.optJSONObject("owner").optString("display_name"));
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(clip(heading,105)).setMessage("Stack Overflow · "+author+" · "+post.optString("content_license")+"\n\n"+plain(post.optString("body"))).setNegativeButton("Close",null).setPositiveButton("Open original",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){browse(a,url);}});
  if(!answer&&post.optInt("answer_count")>0)b.setNeutralButton("Answers",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){
   forum(a,"https://api.stackexchange.com/2.3/questions/"+post.optLong("question_id")+"/answers?site=stackoverflow&sort=votes&pagesize=8&filter=withbody",true);
  }});
  b.show();
 }
 static void forum(final MainActivity a,final String url,final boolean answers){
  final AlertDialog loading=new AlertDialog.Builder(a).setTitle("Stack Overflow").setMessage(answers?"Loading answers…":"Searching questions…").setNegativeButton("Cancel",null).show();
  final Thread thread=new Thread(new Runnable(){public void run(){
   JSONArray found=null;try{found=fetch(url);}catch(Exception ignored){}
   final JSONArray items=found;
   a.runOnUiThread(new Runnable(){public void run(){
    if(a.isFinishing()||!loading.isShowing())return;loading.dismiss();
    if(items==null){toast(a,"Stack Overflow unavailable. Check your connection or try later.");return;}
    if(items.length()==0){toast(a,"No results found");return;}
    String[] titles=new String[items.length()];
    for(int i=0;i<titles.length;i++){
     JSONObject o=items.optJSONObject(i);
     titles[i]=answers?(o.optBoolean("is_accepted")?"Accepted · ":"")+"Score "+o.optInt("score")+" · "+shorten(plain(o.optString("body")),95):plain(o.optString("title"))+" · "+o.optInt("answer_count")+" answers";
    }
    new AlertDialog.Builder(a).setTitle(answers?"Stack Overflow answers":"Stack Overflow questions").setItems(titles,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int i){postView(a,items.optJSONObject(i),answers);}}).setNegativeButton("Close",null).show();
   }});
  }});loading.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){thread.interrupt();}});thread.start();
 }
 static void web(final MainActivity a){
  final String[] names={"Stack Overflow","Reddit","XDA via Google","GitHub Discussions","Open HTTPS link","Download file","View downloads","Download repository"};
  new AlertDialog.Builder(a).setTitle("Forums & downloads").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,final int i){
   if(i==7){repositories(a);return;}if(i==6){downloads(a);return;}
   final EditText field=new EditText(a);field.setSingleLine(true);field.setHint(i<4?"Search terms":"https://…");if(i>=4)field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
   final AlertDialog box=new AlertDialog.Builder(a).setTitle(names[i]).setMessage(i==0?"Sends this search to Stack Overflow.":i<4?"Opens your search in Luma Browser.":i==5?"Paste a direct HTTPS file link. For downloads requiring sign-in, use your browser.":"Open the address in Luma Browser.").setView(field).setNegativeButton("Cancel",null).setPositiveButton(i<4?"Search":i==5?"Review download":"Open",null).create();
   box.show();box.getButton(-1).setOnClickListener(new View.OnClickListener(){public void onClick(View v){
    String input=field.getText().toString().trim();if(input.isEmpty()){field.setError("Enter a value");return;}
    try{String url=searchUrl(i,input);if(i==0)forum(a,url,false);else if(i==5)download(a,url);else browse(a,url);box.dismiss();}
    catch(Exception e){field.setError("Enter a full HTTPS address without spaces or credentials");}
   }});
  }}).setNegativeButton("Close",null).show();
 }
 static void tools(final MainActivity a,LinearLayout parent){
  LinearLayout bar=new LinearLayout(a);
  String[] titles={"Tools ▾","Workspace","Continue"};
  for(int i=0;i<3;i++){
   final int action=i;
   Button b=button(a,titles[i],new View.OnClickListener(){public void onClick(View v){
    if(a.working){toast(a,"Wait for the current reply");return;}
    if(action==1){workspace(a);return;}
    if(action==2){
     if(a.input.length()>0){toast(a,"Send or clear your draft first");return;}
     if(a.turns.length()==0&&a.getPreferences(0).getString("focus","").isEmpty()){toast(a,"Set a goal or start a chat first");return;}
     sendTool(a,"Continue from where we left off. Give me the next useful step.");return;
    }
    LumaHelp.showOptions(new AlertDialog.Builder(a).setTitle("Tools").setItems(new String[]{"Coding assistant","Forums & downloads","Summarize","Draft a reply","Make a checklist","Build Android app","Review Android code","Improve Luma","Remembered corrections","Coding workspace","ADB & Fastboot tools"},new DialogInterface.OnClickListener(){
     public void onClick(DialogInterface d,int i){

      if(i==0)askCode(a,-1,"");else if(i==10)SettingsHome.openDeviceTools(a);else if(i==1)web(a);else if(i==9)ide(a,null);else if(i==8)rules(a);else write(a,i-2);
     }}));
   }});
   b.setMinWidth(0);b.setMinimumWidth(0);b.setTextSize(13);b.setPadding(0,0,0,0);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,i==1?1.3f:1f);lp.setMargins(3,6,3,6);bar.addView(b,lp);
  }
  a.live.tools=bar; parent.addView(bar,parent.indexOfChild(a.input));
 }
 static class Ticket {
  final String text;
  Ticket(String t){text=t;}
 }
 static class Live { boolean sideRunning;String sideQuestion,sideResult; SettingsHome settingsPage; boolean background;TextView alertInfo;Button alertButton,testAlert; Pages pages; TextView where; Button saveLocation; Studio importer; String file;boolean zip,workspaceZip;
  final MainActivity a;
  final java.util.ArrayList<Ticket> queue=new java.util.ArrayList<Ticket>();
  final LinearLayout rows;
  LinearLayout tools; Button previous,settings,download,stop;TextView modelState;Runnable watch;
  final TextView status;
  volatile Job active;
  Live(final MainActivity owner,LinearLayout parent){
   a=owner;
   LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER_VERTICAL);
   status=new TextView(a);status.setTextSize(13);status.setTextColor(0xffabdafa);status.setMaxLines(4);
   status.setText("Ready");line.addView(status,new LinearLayout.LayoutParams(0,-2,1));
   Button stop=button(a,"Stop",new View.OnClickListener(){public void onClick(View v){halt(a,true);}});
   this.stop=stop;stop.setTextColor(0xffffb3b3);line.addView(stop);
   int idx=parent.indexOfChild(a.input);parent.addView(line,idx);
   rows=new LinearLayout(a);rows.setOrientation(1);parent.addView(rows,idx+1);
  }
  void refresh(){
   rows.removeAllViews();
   int count=0;
   for(final Ticket t:queue){
    LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);
    TextView label=new TextView(a);label.setTextColor(0xffd6e2ff);label.setTextSize(14);
    label.setText("Queued "+(++count)+"  ·  "+shorten(t.text,62));row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
    Button x=button(a,"×",new View.OnClickListener(){public void onClick(View v){queue.remove(t);refresh();}});
    x.setContentDescription("Remove queued message "+count);x.setTextSize(21);row.addView(x,new LinearLayout.LayoutParams(dp(x,48),-2));rows.addView(row);
   }
  }
 }
 static String shorten(String s,int n){s=s.replaceAll("\\s+"," ").trim();return s.length()>n?s.substring(0,n-1)+"…":s;}
 static final ThreadLocal<Job> running=new ThreadLocal<Job>();
 static class Job implements Runnable {
  final MainActivity a;final String question,requestId;final boolean edit,firstMessage;final Runnable work;
  volatile String goal;
  volatile String phase="Preparing local model";volatile boolean cancelled,started;
  volatile String previousPhase="";
  java.util.concurrent.Future<?> future;
  final long since=android.os.SystemClock.elapsedRealtime();
  Job(MainActivity owner,String q,boolean e,Runnable r){
   a=owner;question=q;edit=e;work=r;requestId=java.util.UUID.randomUUID().toString();
   firstMessage=!a.shared&&!e&&a.turns.length()==0;
   String g=a.shared||e?"":conversationGoal(a.turns);
   goal=shorten(g.isEmpty()?showQuestion(q):g,80);
  }
  void tick(){
   if(a.live.active!=this)return;
   long seconds=(android.os.SystemClock.elapsedRealtime()-since)/1000;
   if(a.getPreferences(0).getBoolean("progress_summary",true))
    a.live.status.setText("Goal · "+goal+"\n"+(previousPhase.isEmpty()?"":"• "+previousPhase+"\n")+"• "+phase+" · "+seconds+"s");
   else a.live.status.setText("Working…");
   FloatWindow.progress();
   a.live.status.postDelayed(new Runnable(){public void run(){tick();}},1000);
  }
  public void run(){
   running.set(this);
   try{started=true;if(!cancelled)work.run();}finally{running.remove();}
  }
 }
 static void checkStarted(Process child){try{check();}catch(java.util.concurrent.CancellationException e){child.destroy();throw e;}}
 static void check(){
  Job j=running.get();
  if(Thread.currentThread().isInterrupted()||(j!=null&&j.cancelled))throw new java.util.concurrent.CancellationException();
 }
 static void phase(String text){
  check();
  Job job=running.get();
  if(job!=null&&!text.equals(job.phase)){
   job.previousPhase=job.phase;
   job.phase=text;
  }
 }
 static void dictate(EditText field,CharSequence words){
  if(field.length()>0&&!Character.isWhitespace(field.getText().charAt(field.length()-1)))field.append(" ");
  field.append(words);
 }
 static void enable(View v,boolean ok){
  if(v==null)return;
  if(v instanceof LinearLayout){
   LinearLayout group=(LinearLayout)v;
   for(int i=0;i<group.getChildCount();i++)enable(group.getChildAt(i),ok);
  }else {v.setEnabled(ok);v.setAlpha(ok?1f:0.45f);}
 }
 static void sync(MainActivity a){
  Live l=a.live;if(l==null)return;
  boolean listening=a.recognizer!=null, pending=!a.pendingSteps.isEmpty();
  boolean free=!pending&&!listening&&!a.working;
  enable(l.settings,free);enable(a.modelButton,free);enable(a.settingsPanel,free);enable(a.edit,free);
  enable(l.previous,free);enable(l.tools,free);
  enable(a.talk,listening||free);
  boolean queue=a.working&&l.active!=null&&!l.active.edit&&!a.shared;
  enable(a.ask,free||queue);
  if(a.ask!=null)a.ask.setText(queue?"Queue":"Send");
  if(!a.working)l.status.setText(listening?"Listening…":pending?"Review the next step or cancel the plan":"Ready");
  updateInput(a);updateStop(a);refreshPanel(a);
 }
 static void begin(MainActivity a,boolean edit,String text,Runnable task){
  if(a.live.pages!=null&&!a.working)a.live.pages.select(true);a.stopAudio();Job j=new Job(a,text,edit,task);a.live.active=j;
  if(!edit&&!a.shared){
   try{
    a.turns.put(new JSONObject().put("you",text).put("luma","Interrupted before reply").put("interrupted",true).put("pending",true).put("pendingId",j.requestId));
    a.getPreferences(0).edit().putString("conversations",a.turns.toString()).apply();
   }catch(JSONException ignored){}
  }
  a.working=true;a.edit.setEnabled(false);a.output.setText("");
  if(a.ask!=null){a.ask.setEnabled(true);a.ask.setText("Queue");}
  if(!edit&&!a.shared)a.input.setText("");
  sync(a);render(a);FloatWindow.syncChat();j.tick();j.future=MainActivity.worker.submit(j);
 }
 static void enqueue(MainActivity a){
  String text=a.input.getText().toString().trim();
  if(text.isEmpty()||text.length()>1600){toast(a,"Enter 1–1,600 characters");return;}
  if(text.startsWith("/btw")||text.startsWith("/schedule")){toast(a,"Finish the current reply before using a slash command");return;}
  if(a.live.active==null||a.shared||a.live.active.edit){toast(a,"Finish editing first");return;}
  route(a,text,recent(a),false,true);
 }
 static void deliver(final MainActivity a,final Runnable reply){
  final Job job=running.get();if(job==null||job.cancelled)return;
  a.runOnUiThread(new Runnable(){public void run(){
   Live l=a.live;
   if(job.cancelled||l.active!=job||a.isFinishing())return;
   l.active=null;
   if(!job.edit&&!a.shared)removePending(a.turns,job.requestId);
   int before=a.turns.length();
   reply.run();
   if(job.firstMessage&&before==0&&a.turns.length()>0){
    try{
     a.turns.getJSONObject(0).put("autoGoal",job.goal);
     a.getPreferences(0).edit().putString("conversations",a.turns.toString()).apply();
     render(a);
    }catch(JSONException ignored){}
   }
   if(!job.edit&&!a.shared&&a.turns.length()>before&&l.background)alert(a,false);
   if(a.ask!=null)a.ask.setText("Send");
   if(!job.edit&&!a.shared&&a.turns.length()==before){
    interrupted(a,job,"No reply");if(a.input.length()==0&&l.queue.isEmpty())a.input.setText(job.question);
   }
   sync(a);watchSpeech(a);FloatWindow.syncChat();
   if(!l.queue.isEmpty()){
    Ticket next=l.queue.remove(0);l.refresh();
    String draft=a.input.getText().toString();a.queuedChat(next.text);a.input.setText(draft);a.input.setSelection(draft.length());
   }
  }});
 }
 static void interrupted(MainActivity a,Job j,String reason){
  try{
   a.turns.put(new JSONObject().put("you",j.question).put("luma",reason).put("interrupted",true));
   a.getPreferences(0).edit().putString("conversations",a.turns.toString()).apply();
  }catch(JSONException ignored){}
  render(a);
 }
 static void halt(MainActivity a,boolean show){
  Live l=a.live;if(l==null)return;
  if(l.sideRunning){l.sideRunning=false;l.sideQuestion=null;l.sideResult=null;}
  Job j=l.active;l.active=null;l.queue.clear();l.refresh();
  if(j!=null){
   j.cancelled=true;if(j.future!=null)j.future.cancel(true);
   OnDevice m=j.started?MainActivity.engine:null;
   if(m!=null){Process child=m.process;if(child!=null)try{child.destroy();}catch(RuntimeException ignored){}}
   if(!j.edit&&!a.shared){removePending(a.turns,j.requestId);interrupted(a,j,"Stopped");}
  }
  a.stopAudio();a.pendingSteps.clear();if(a.nextStep!=null)a.nextStep.setVisibility(8);
  a.working=false;a.edit.setEnabled(true);if(a.ask!=null){a.ask.setEnabled(true);a.ask.setText("Send");}
  if(j!=null){a.output.setText("");render(a);}
  sync(a);l.status.setText(show?"Stopped":"Ready");FloatWindow.syncChat();
 }
 static void install(final MainActivity a){
  if(!a.shared&&recoverPending(a.turns))
   a.getPreferences(0).edit().putString("conversations",a.turns.toString()).apply();
  LumaHelp.attach(a.ask);LumaHelp.attach(a.talk);LumaHelp.attach(a.edit);LumaHelp.attach(a.modelButton);
  final TextView out=a.output;LinearLayout parent=(LinearLayout)out.getParent();int n=parent.indexOfChild(out);
  parent.removeView(out);final ScrollView pane=new Pane(a);scroll(pane);pane.addView(out);parent.addView(pane,n);
  final Button c=copy(out);parent.addView(c,n+1);
  out.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int x,int y,int z){}
   public void afterTextChanged(Editable e){}
   public void onTextChanged(CharSequence t,int x,int y,int z){
    int vis=t.length()==0?8:0;pane.setVisibility(vis);c.setVisibility(vis);pane.scrollTo(0,0);
   }});
  out.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){
   int h=Math.min(dp(v,240),b-t);if(h>0&&pane.getLayoutParams().height!=h){ViewGroup.LayoutParams lp=pane.getLayoutParams();lp.height=h;pane.setLayoutParams(lp);}
  }});
  out.setText(out.getText());
  out.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence t,int x,int y,int z){}
   public void afterTextChanged(Editable t){}
   public void onTextChanged(CharSequence t,int x,int y,int z){
    if(t.length()>0&&a.settingsPanel!=null&&a.settingsPanel.isShown())toast(a,t.toString());
   }
  });
  a.live=new Live(a,parent);bind(a);LumaBrowser.attachChat(a);
  if(a.historyScroll==null)return;
  render(a);
  tools(a,parent);
  LinearLayout bar=new LinearLayout(a);int g=dp(bar,4);bar.setPadding(0,g,0,g);
  for(int i=0;i<2;i++){
   final boolean fresh=i==0;
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMargins(g,g,g,g);
   bar.addView(button(a,fresh?"+ New chat":"Previous chats",new View.OnClickListener(){public void onClick(View v){choose(a,fresh);}}),lp);
  }
  a.live.previous=(Button)bar.getChildAt(1);parent.addView(bar,parent.indexOfChild(a.historyScroll));
 }
 static JSONArray archive(MainActivity a)throws JSONException{return new JSONArray(a.getPreferences(0).getString("pastChats","[]"));}
 static boolean removePending(JSONArray turns,String id){
  for(int i=turns.length()-1;i>=0;i--){
   JSONObject entry=turns.optJSONObject(i);
   if(entry!=null&&entry.optBoolean("pending")&&id.equals(entry.optString("pendingId"))){
    turns.remove(i);return true;
   }
  }
  return false;
 }
 static boolean recoverPending(JSONArray turns){
  boolean changed=false;
  for(int i=0;i<turns.length();i++){
   JSONObject entry=turns.optJSONObject(i);
   if(entry!=null&&entry.optBoolean("pending")){
    entry.remove("pending");entry.remove("pendingId");changed=true;
   }
  }
  return changed;
 }
 static void choose(final MainActivity a,boolean fresh){
  try{
   if(fresh)halt(a,false);
   final JSONArray list=archive(a);
   if(fresh){swap(a,list,-1);return;}
   if(list.length()==0){toast(a,"No previous chats yet");return;}
   String[] titles=new String[list.length()];
   for(int i=0;i<titles.length;i++){
    JSONArray chat=list.getJSONArray(i);String title=chat.getJSONObject(0).optString("you").trim().replace('\n',' ');
    titles[i]=(title.length()>45?title.substring(0,45)+"…":title)+(chat.getJSONObject(0).optBoolean("notesOnly")?"  ·  Draft":"  ·  "+chat.length());
   }
   new AlertDialog.Builder(a).setTitle("Previous chats").setItems(titles,new DialogInterface.OnClickListener(){
    public void onClick(DialogInterface d,int i){try{swap(a,list,i);}catch(Exception e){toast(a,"Could not open chat");}}
   }).setNegativeButton("Close",null).show();
  }catch(Exception e){toast(a,"Could not read saved chats");}
 }
 static void swap(MainActivity a,JSONArray list,int index)throws JSONException{
  swap(a,list,index,a.getPreferences(0).getString(ChatProjects.ACTIVE,""));
 }
 static void swap(MainActivity a,JSONArray list,int index,String newProject)throws JSONException{
  if(a.working||!a.pendingSteps.isEmpty()){toast(a,"Finish the current request first");return;}
  JSONArray next=index<0?new JSONArray():list.getJSONArray(index), rest=new JSONArray();
  String goal=a.getPreferences(0).getString("focus","");
  String oldProject=a.getPreferences(0).getString(ChatProjects.ACTIVE,"");
  String destination=index<0?newProject:ChatProjects.group(next);
  String draft=a.input.getText().toString();
  if(a.turns.length()>0){a.turns.getJSONObject(0).put("focus",goal).put("draft",draft).put("project",oldProject);rest.put(a.turns);}
  else if(!goal.isEmpty()||!draft.isEmpty()){rest.put(new JSONArray().put(new JSONObject().put("notesOnly",true).put("you",goal.isEmpty()?draft:goal).put("draft",draft).put("focus",goal).put("project",oldProject)));}
  String savedDraft=next.length()==0?"":next.getJSONObject(0).optString("draft");
  String restored=next.length()==0?"":next.getJSONObject(0).optString("focus");
  if(next.length()>0&&next.getJSONObject(0).optBoolean("notesOnly"))next=new JSONArray();
  for(int i=0;i<list.length();i++)if(i!=index)rest.put(list.getJSONArray(i));
  a.getPreferences(0).edit().putString("focus",restored).putString(ChatProjects.ACTIVE,destination).putString("pastChats",rest.toString()).putString("conversations",next.toString()).apply();
  if(a.live.pages!=null)a.live.pages.select(true);a.stopAudio();a.live.sideRunning=false;a.live.sideQuestion=null;a.live.sideResult=null;a.turns=next;a.input.setText(savedDraft);a.input.setSelection(savedDraft.length());a.output.setText("");if(a.nextStep!=null)a.nextStep.setVisibility(8);render(a);sync(a);
 }
}
