package app.a17.assistant;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Base64;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONException;

public final class CodeConsole extends Activity {
 static final int MAX_SOURCE=131072;
 private static final int MAX_INPUT=8192;
 private static final long HOST_TIMEOUT=10000;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private LinearLayout root;
 private EditText stdin;
 private TextView output,status;
 private ScrollView transcript;
 private Button run,stop,copy;
 private WebView runtime;
 private String source;
 private String filename;
 private boolean python;
 private int runId;
 private long started;

 static void open(MainActivity owner,String filename,String source){
  owner.startActivity(new Intent(owner,CodeConsole.class)
   .putExtra("file",filename).putExtra("source",source));
 }

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  filename=getIntent().getStringExtra("file");
  source=getIntent().getStringExtra("source");
  if(filename==null||source==null||source.length()>MAX_SOURCE){finish();return;}
  python=filename.toLowerCase(java.util.Locale.ROOT).endsWith(".py");

  root=NativeUi.column(this);
  int pad=NativeUi.dp(root,10);
  root.setPadding(pad,pad,pad,pad);
  LinearLayout header=NativeUi.row(root);
  NativeUi.button(header,"‹ Editor",this::finish);
  TextView title=new TextView(this);
  title.setText(python?"MicroPython console":"JavaScript console");
  title.setTextColor(-1);
  title.setTextSize(20);
  title.setPadding(pad,0,0,0);
  header.setGravity(android.view.Gravity.CENTER_VERTICAL);
  header.addView(title,new LinearLayout.LayoutParams(0,-2,2));
  NativeUi.note(root,filename+" · Offline");
  stdin=new EditText(this);
  stdin.setHint(python?"Program input for input(), one line at a time":"Program input for readLine(), one line at a time");
  stdin.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  stdin.setMaxLines(3);
  stdin.setTextColor(-1);
  stdin.setHintTextColor(0xffb9c8df);
  stdin.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(MAX_INPUT)});
  root.addView(stdin,new LinearLayout.LayoutParams(-1,-2));

  LinearLayout actions=NativeUi.row(root);
  run=NativeUi.button(actions,"Run",this::start);
  stop=NativeUi.button(actions,"Stop",()->finishRun("Stopped"));
  copy=NativeUi.button(actions,"Copy output",()->NativeUi.copy(this,"Luma console output",output.getText().toString()));
  status=NativeUi.note(root,"Ready. Enter input if your code needs it, then tap Run.");
  status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  output=new TextView(this);
  output.setTextColor(0xffe1eafa);
  output.setTypeface(android.graphics.Typeface.MONOSPACE);
  output.setPadding(pad,pad,pad,pad);
  output.setTextIsSelectable(true);
  transcript=new ScrollView(this);
  transcript.setFillViewport(true);
  transcript.setBackground(NativeUi.fill(transcript,0xff101929,14));
  transcript.addView(output);
  root.addView(transcript,new LinearLayout.LayoutParams(-1,0,1));
  setContentView(root);
  Chats.borders(getWindow(),root,10);
  root.setFocusableInTouchMode(true);
  root.requestFocus();
  controls(false);
  if(state!=null){
   stdin.setText(state.getString("input",""));
   output.setText(state.getString("output",""));
   status.setText(state.getBoolean("running")?"Run interrupted by closing or rotating this view.":state.getString("status","Ready"));
   controls(false);
  }
 }

 private static String encode(String text){
  return Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP);
 }

 private String program(){
  // Embed input as data, so quotes and newlines cannot alter the harness.
  String input=stdin.getText().toString().replace("\r\n","\n").replace('\r','\n');
  if(python){
   String code="from binascii import a2b_base64 as _luma_decode\n"
    +"_luma_raw = _luma_decode(b'"+encode(input)+"').decode()\n"
    +"_luma_lines = iter(_luma_raw.split('\\n') if _luma_raw else [])\n"
    +"def input(prompt=''):\n"
    +"    if prompt: print(prompt, end='')\n"
    +"    try: return next(_luma_lines)\n"
    +"    except StopIteration: raise EOFError('No more program input')\n"
    +source;
   return encode(code);
  }
  String prefix="const _lumaInput = new TextDecoder().decode(Uint8Array.from(atob('"+encode(input)
   +"'), c => c.charCodeAt(0)));\n"
   +"const _lumaLines = _lumaInput ? _lumaInput.split('\\n') : [];\n"
   +"const readLine = () => _lumaLines.length ? _lumaLines.shift() : null;\n";
  return encode(prefix+source);
 }

 private void start(){
  if(runtime!=null)return;
  output.setText("");
  status.setText("Starting local runtime…");
  try{
   String page=python?Chats.offlinePython(this).replace("PYCODE",program()):Chats.RUNNER.replace("PAYLOAD",program());
   WebView hidden=new WebView(this);
   hidden.getSettings().setAllowFileAccess(false);
   hidden.getSettings().setAllowContentAccess(false);
   hidden.getSettings().setBlockNetworkLoads(true);
   hidden.getSettings().setDomStorageEnabled(false);
   hidden.getSettings().setJavaScriptEnabled(true);
   hidden.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   hidden.setAlpha(0f);
   hidden.setWebViewClient(new WebViewClient(){
    @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
    @Override public boolean onRenderProcessGone(WebView view,android.webkit.RenderProcessGoneDetail detail){
     if(runtime==view)finishRun("Runtime stopped. Try a smaller program.");
     return true;
    }
   });
   runtime=hidden;
   int ticket=++runId;
   root.addView(hidden,new LinearLayout.LayoutParams(1,1));
   controls(true);
   started=SystemClock.elapsedRealtime();
   hidden.loadData(encode(page),"text/html","base64");
   ui.postDelayed(()->poll(ticket),150);
  }catch(Exception unavailable){finishRun("The offline runtime could not start.");}
 }

 private void poll(int ticket){
  if(runtime==null||ticket!=runId||isDestroyed())return;
  if(SystemClock.elapsedRealtime()-started>HOST_TIMEOUT){finishRun("Stopped after timeout");return;}
  runtime.evaluateJavascript("(function(){var s=document.getElementById('state'),o=document.getElementById('out');"
   +"return s&&o?[s.textContent,o.textContent.slice(0,30000)]:null;})()",value->{
   if(runtime==null||ticket!=runId||isDestroyed())return;
   if(value!=null&&value.startsWith("["))try{
    JSONArray state=new JSONArray(value);
    String text=state.optString(1);
    if(!text.contentEquals(output.getText())){
     output.setText(text);
     transcript.post(()->transcript.fullScroll(View.FOCUS_DOWN));
    }
    String phase=state.optString(0);
    if(!phase.startsWith("Running")){finishRun(phase);return;}
    status.setText("Running offline…");
    copy.setEnabled(output.length()>0);
   }catch(JSONException ignored){}
   ui.postDelayed(()->poll(ticket),150);
  });
 }

 private void controls(boolean running){
  run.setEnabled(!running);
  stop.setEnabled(running);
  stdin.setEnabled(!running);
  copy.setEnabled(output.length()>0);
 }

 private void finishRun(String result){
  runId++;
  ui.removeCallbacksAndMessages(null);
  WebView old=runtime;
  runtime=null;
  if(old!=null){root.removeView(old);old.stopLoading();old.destroy();}
  status.setText(result);
  controls(false);
 }

 @Override protected void onPause(){
  if(runtime!=null)finishRun("Stopped when the console left the foreground");
  super.onPause();
 }

 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(stdin==null)return;
  state.putString("input",stdin.getText().toString());
  state.putString("output",output.getText().toString());
  state.putString("status",status.getText().toString());
  state.putBoolean("running",runtime!=null);
 }

 @Override protected void onDestroy(){
  if(runtime!=null)finishRun("Stopped");
  super.onDestroy();
 }
}
