package app.a17.assistant;

import android.app.*;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import org.json.*;

public final class EmulatorPanel extends Activity {
 private static final String BASE="http://127.0.0.1:8765";
 private static volatile String sessionKey="";
 private static volatile String sessionBase=BASE;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private TextView status,profile;
 private LinearLayout link;
 private Button pairing,inspect;
 private byte[] currentJpeg;
 private int connectionGeneration;
 private boolean expanded;
 private ImageView screen;
 private Bitmap picture;
 private Switch control;
 private volatile boolean visible;
 private boolean busy,sending,connected,hasFrame;
 private long frameId,gestureFrame;
 private float startX,startY;
 private EditText token,address;

 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout root=NativeUi.page(this,"Emulator",this::finish);
  LinearLayout onPhone=NativeUi.card(root,"Emulator or app on this phone");
  NativeUi.note(onPhone,"Choose an installed emulator or another app to open. Use Luma's floater for chat and Live View to share the screen.");
  NativeUi.button(onPhone,"Choose an app",this::chooseApp);
  NativeUi.button(onPhone,"Share screen with Luma",()->Chats.vision(this));
  NativeUi.button(onPhone,"Allow Luma over other apps",()->{
   Intent intent=new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
    android.net.Uri.parse("package:"+getPackageName()));
   try{startActivity(intent);}catch(RuntimeException error){Chats.toast(this,"Open Android settings to allow display over apps");}
  });
  NativeUi.note(onPhone,"Opening and viewing are available here. Luma does not yet tap or type in the chosen app.");
  LinearLayout overview=NativeUi.card(root,"Emulator display");
  profile=NativeUi.note(overview,"Connect a compatible local emulator bridge.");
  status=NativeUi.note(overview,"Enter the key from the local bridge to start viewing.");
  pairing=NativeUi.button(overview,"Bridge settings",this::togglePairing);
  link=NativeUi.card(root,"Local pairing");
  status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  NativeUi.note(link,"Use the Luma bridge with a local emulator. Enter a loopback address and port to add a custom bridge.");
  address=new EditText(this);address.setSingleLine(true);
  address.setTextColor(-1);address.setHintTextColor(0xffb9c8df);
  address.setText(sessionBase);address.setHint(BASE);
  link.addView(address);
  token=new EditText(this);token.setHint("Local bridge key");token.setTextColor(-1);token.setHintTextColor(0xffb9c8df);
  token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
  token.setImeOptions(0x1000000);
  token.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
  token.setSaveEnabled(false);
  if(!sessionKey.isEmpty())token.setHint("Key set for this session");
  link.addView(token);
  LinearLayout linkActions=NativeUi.row(link);
  NativeUi.button(linkActions,"Connect",this::connect);
  NativeUi.button(linkActions,"Copy local URL",()->NativeUi.copy(this,"Emulator address",address.getText().toString().trim()));
  NativeUi.button(link,"Connection help",this::connectionHelp);
  NativeUi.button(link,"Moto G Power profile",()->new AlertDialog.Builder(this)
   .setTitle("Moto G Power 5G (2024)")
   .setMessage("The compatible computer emulator profile uses a 1080 × 2400 display and 2 GB RAM. It runs a generic Android system image. The MediaTek chipset and Motorola firmware are not emulated. Start the MotoGPower2024 profile on the computer, then connect its Luma bridge.")
   .setPositiveButton("Close",null).show());
  link.setVisibility(sessionKey.isEmpty()?View.VISIBLE:View.GONE);
  LinearLayout mirror=NativeUi.card(root,"Live feed");
  screen=new ImageView(this);screen.setContentDescription("Paired emulator display");
  screen.setScaleType(ImageView.ScaleType.FIT_CENTER);
  screen.setBackground(NativeUi.fill(screen,0xff080f18,14));
  mirror.addView(screen,new LinearLayout.LayoutParams(-1,defaultHeight()));
  screen.setOnTouchListener((v,e)->touch(e));
  LinearLayout views=NativeUi.row(mirror);
  NativeUi.button(views,"Enlarge",this::toggleExpanded);
  inspect=NativeUi.button(views,"Inspect frame",this::inspectFrame);
  updateActions();
  control=new Switch(this);
  control.setText("Enable emulator controls");control.setTextColor(-1);mirror.addView(control);
  LinearLayout navigation=NativeUi.row(mirror);
  NativeUi.button(navigation,"Back",()->send("back",null));
  NativeUi.button(navigation,"Home",()->send("home",null));
  NativeUi.button(navigation,"Recent",()->send("recent",null));
  LinearLayout actions=NativeUi.row(mirror);
  NativeUi.button(actions,"Wake",()->send("wake",null));
  NativeUi.button(actions,"Open Luma",()->send("luma",null));
  NativeUi.note(mirror,"Viewing is read-only until you enable controls.");
 }
 private void chooseApp(){
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  PackageManager manager=getPackageManager();
  java.util.List<ResolveInfo> apps=manager.queryIntentActivities(launcher,0);
  apps.sort(new ResolveInfo.DisplayNameComparator(manager));
  if(apps.isEmpty()){Chats.toast(this,"No launchable apps found");return;}
  String[] labels=new String[apps.size()];
  for(int i=0;i<labels.length;i++)labels[i]=apps.get(i).loadLabel(manager).toString();
  new AlertDialog.Builder(this).setTitle("Choose an emulator or app")
   .setItems(labels,(dialog,index)->{
    ActivityInfo app=apps.get(index).activityInfo;
    Intent launch=new Intent(launcher).setClassName(app.packageName,app.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try{startActivity(launch);}catch(RuntimeException error){Chats.toast(this,"Could not open the selected app");}
   }).setNegativeButton("Cancel",null).show();
 }
 private int defaultHeight(){
  return NativeUi.dp(screen,getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE?230:340);
 }
 private void togglePairing(){
  boolean show=link.getVisibility()!=View.VISIBLE;
  link.setVisibility(show?View.VISIBLE:View.GONE);
  pairing.setText(show?"Hide bridge settings":"Bridge settings");
 }
 private void toggleExpanded(){
  expanded=!expanded;
  android.view.ViewGroup.LayoutParams size=screen.getLayoutParams();
  size.height=expanded?Math.max(defaultHeight(),getResources().getDisplayMetrics().heightPixels*2/3):defaultHeight();
  screen.setLayoutParams(size);
 }
 private void inspectFrame(){
  if(!hasFrame||currentJpeg==null)return;
  startActivity(new Intent(this,Vision.class).putExtra(Vision.EMULATOR_FRAME,currentJpeg));
 }
 private void connectionHelp(){
  new AlertDialog.Builder(this).setTitle("Connect the local emulator")
   .setMessage("Start an Android emulator and a compatible Luma bridge. Connect this phone to the computer and forward the bridge port using ADB reverse. Enter the loopback URL and bridge key here. A custom emulator needs a running bridge that provides Luma's status, frame and action endpoints.")
   .setPositiveButton("Done",null).show();
 }
 private void clearDisplay(){
  hasFrame=false;
  frameId=0;
  currentJpeg=null;
  if(picture!=null){screen.setImageDrawable(null);picture.recycle();picture=null;}
  updateActions();
 }
 private void updateActions(){
  if(inspect!=null)inspect.setEnabled(hasFrame&&currentJpeg!=null);
 }
 private void connect(){
  String url=address.getText().toString().trim();
  if(!url.matches("http://127\\.0\\.0\\.1:[0-9]{1,5}")){
   address.setError("Use http://127.0.0.1: followed by a port");return;
  }
  int port=Integer.parseInt(url.substring(url.lastIndexOf(':')+1));
  if(port<1||port>65535){address.setError("Port must be 1–65535");return;}
  String input=token.getText().toString().trim();
  if(!url.equals(sessionBase)&&input.isEmpty()){
   token.setError("Enter the key for this bridge");return;
  }
  if(!input.isEmpty()){
   if(!input.matches("[a-zA-Z0-9_-]{24,100}")){token.setError("Enter the local bridge key");return;}
   sessionKey=input;token.setText("");token.setHint("Key set for this session");
  }
  if(sessionKey.isEmpty()){token.setError("Enter the local bridge key");return;}
  sessionBase=url;
  connectionGeneration++;
  connected=false;control.setChecked(false);clearDisplay();
  if(link.getVisibility()==View.VISIBLE)togglePairing();
  ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(token.getWindowToken(),0);
  status.setText("Connecting…");
  refresh();
 }
 private final Runnable poll=new Runnable(){public void run(){
  if(!visible)return;
  refresh();ui.postDelayed(this,1200);
 }};
 private void refresh(){
  if(!visible||isDestroyed()||sessionKey.isEmpty()||busy||sending||gestureFrame!=0)return;
  busy=true;
  final long previous=frameId;
  final String key=sessionKey;
  final String base=sessionBase;
  final int ticket=connectionGeneration;
  worker.submit(()->{
   try{
    JSONObject info=new JSONObject(new String(request(base,"/status",null,key),"UTF-8"));
    long timestamp=info.optLong("frame");
    byte[] raw=null;
    Bitmap decoded=null;
    if(timestamp!=0&&timestamp!=previous){
     raw=request(base,"/frame?id="+timestamp,null,key);
     if(raw!=null)decoded=BitmapFactory.decodeByteArray(raw,0,raw.length);
    }
    final Bitmap next=decoded;
    final byte[] jpeg=raw;
    ui.post(()->{
     busy=false;
     if(isDestroyed()||!visible||ticket!=connectionGeneration||gestureFrame!=0){
      if(next!=null)next.recycle();
      return;
     }
     connected=info.optBoolean("ready");
     status.setText(info.optString("status","Waiting for emulator"));
     profile.setText(info.optString("profile","Emulator")+" · "+info.optInt("ram_mb",2048)+" MB RAM");
     if(next!=null){
      Bitmap old=picture;picture=next;screen.setImageBitmap(next);
      if(old!=null)old.recycle();
      frameId=timestamp;currentJpeg=jpeg;hasFrame=true;
     }else if(timestamp==0){
      clearDisplay();
     }else if(timestamp!=previous){
      status.setText("Waiting for the next frame…");
      hasFrame=false;
     }
     if(!connected)control.setChecked(false);
     updateActions();
    });
   }catch(Exception error){ui.post(()->{
    busy=false;
    if(isDestroyed()||!visible||ticket!=connectionGeneration)return;
    connected=false;control.setChecked(false);clearDisplay();
    status.setText(error instanceof SecurityException?"Bridge key rejected. Check Bridge settings.":"Bridge unavailable. Check the emulator and ADB reverse.");
   });}
  });
 }

 private boolean touch(MotionEvent event){
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_CANCEL){gestureFrame=0;return true;}
  if(!control.isChecked()||!connected||!hasFrame||picture==null){
   gestureFrame=0;return false;
  }
  RectF rect=new RectF(0,0,picture.getWidth(),picture.getHeight());
  screen.getImageMatrix().mapRect(rect);
  if(rect.isEmpty())return false;
  float x=(event.getX()-rect.left)/rect.width(),y=(event.getY()-rect.top)/rect.height();
  if(action==MotionEvent.ACTION_DOWN){
   if(!inBounds(x,y))return false;
   startX=x;startY=y;gestureFrame=frameId;
   screen.getParent().requestDisallowInterceptTouchEvent(true);
   return true;
  }
  if(action==MotionEvent.ACTION_UP){
   long startFrame=gestureFrame;gestureFrame=0;
   if(startFrame==0||!inBounds(x,y))return true;
   try{
    JSONObject position=new JSONObject().put("x",startX).put("y",startY).put("frame",startFrame);
    if(Math.hypot(x-startX,y-startY)>0.025){
     position.put("x2",x).put("y2",y);send("swipe",position);
    }else{screen.performClick();send("tap",position);}
   }catch(JSONException ignored){}
  }
  return true;
 }
 private static boolean inBounds(float x,float y){return x>=0&&x<1&&y>=0&&y<1;}
 private void send(String command,JSONObject input){
  if(!visible)return;
  if(!control.isChecked()){Chats.toast(this,"Enable emulator controls first");return;}
  if(!connected){Chats.toast(this,"Connect to a running emulator first");return;}
  if(sending){Chats.toast(this,"Wait for the current emulator command");return;}
  sending=true;
  final String key=sessionKey;
  final String base=sessionBase;
  worker.submit(()->{
   String message;
   try{
    if(!visible)throw new IOException("Console closed");
    JSONObject body=input==null?new JSONObject():input;
    body.put("action",command);
    JSONObject result=new JSONObject(new String(request(base,"/action",body,key),"UTF-8"));
    message=result.optBoolean("ok")?"Command sent":"Command unavailable";
   }catch(Exception e){message="Emulator command failed";}
   String response=message;
   ui.post(()->{sending=false;if(!isDestroyed()){status.setText(response);ui.postDelayed(this::refresh,350);}});
  });
 }
 private byte[] request(String base,String path,JSONObject payload,String key)throws Exception{
  HttpURLConnection http=(HttpURLConnection)new URL(base+path).openConnection(Proxy.NO_PROXY);
  http.setInstanceFollowRedirects(false);
  http.setRequestProperty("Authorization","Bearer "+key);
  http.setConnectTimeout(2500);http.setReadTimeout(10000);
  try{
   if(payload!=null){
    byte[] bytes=payload.toString().getBytes("UTF-8");
    http.setRequestMethod("POST");http.setDoOutput(true);http.setFixedLengthStreamingMode(bytes.length);
    http.setRequestProperty("Content-Type","application/json");
    try(OutputStream output=http.getOutputStream()){output.write(bytes);}
   }
   int code=http.getResponseCode();
   if(code==401)throw new SecurityException();
   if(code==404&&path.startsWith("/frame"))return null;
   if(code!=200)throw new IOException("Bridge returned "+code);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();
   try(InputStream in=http.getInputStream()){
    byte[] buffer=new byte[8192];int n;
    while((n=in.read(buffer))!=-1){if(bytes.size()+n>3000000)throw new IOException();bytes.write(buffer,0,n);}
   }
   return bytes.toByteArray();
  }finally{http.disconnect();}
 }
 @Override protected void onResume(){super.onResume();visible=true;ui.post(poll);}
 @Override protected void onPause(){visible=false;gestureFrame=0;control.setChecked(false);ui.removeCallbacks(poll);super.onPause();}
 @Override protected void onDestroy(){
  worker.shutdownNow();ui.removeCallbacksAndMessages(null);
  if(picture!=null){screen.setImageDrawable(null);picture.recycle();}
  super.onDestroy();
 }
}
