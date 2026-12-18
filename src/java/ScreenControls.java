package app.a17.assistant;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.Objects;

public final class ScreenControls extends AccessibilityService {
 static final String ENABLED="enabled";
 private SharedPreferences preferences;
 private WindowManager windows;
 private ScrollView overlay;
 private LinearLayout buttons;
 private String displayedPackage="";
 private int displayedWindow=-1;
 private boolean expanded;
 private String lastAction="";
 private ActionPulse pulse;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final SharedPreferences.OnSharedPreferenceChangeListener preferencesChanged=(prefs,key)->refresh();

 static SharedPreferences preferences(Context context){
  return context.getSharedPreferences("screen_controls",MODE_PRIVATE);
 }

 static boolean allowed(boolean enabled,boolean selected,String packageName,String ownPackage,boolean locked){
  return enabled&&selected&&!locked&&packageName!=null&&!packageName.isEmpty()
   &&!packageName.equals(ownPackage)&&!packageName.equals("com.android.systemui");
 }

 @Override protected void onServiceConnected(){
  windows=getSystemService(WindowManager.class);
  preferences=preferences(this);
  preferences.registerOnSharedPreferenceChangeListener(preferencesChanged);
  refresh();
 }

 @Override public void onAccessibilityEvent(AccessibilityEvent event){
  if(event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
    ||event.getEventType()==AccessibilityEvent.TYPE_WINDOWS_CHANGED)refresh();
 }

 @Override public void onInterrupt(){hide();}

 private String permittedPackage(AccessibilityNodeInfo root){
  if(root==null||root.getPackageName()==null||preferences==null)return "";
  String name=root.getPackageName().toString();
  android.app.KeyguardManager keyguard=getSystemService(android.app.KeyguardManager.class);
  return allowed(preferences.getBoolean(ENABLED,true),preferences.getBoolean("app:"+name,false),
   name,getPackageName(),keyguard==null||keyguard.isKeyguardLocked())?name:"";
 }

 private void refresh(){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  String name=permittedPackage(root);
  if(name.isEmpty()){hide();return;}
  int window=root.getWindowId();
  if(overlay==null||!name.equals(displayedPackage)||displayedWindow!=window){
   hide();
   displayedPackage=name;
   displayedWindow=window;
   overlay=new ScrollView(this);
   buttons=NativeUi.column(this);
   buttons.setBackground(NativeUi.fill(buttons,0xff202b28,14));
   overlay.addView(buttons);
   render(root);
   WindowManager.LayoutParams positioning=new WindowManager.LayoutParams(
    WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
   positioning.gravity=Gravity.TOP|Gravity.END;
   positioning.y=NativeUi.dp(overlay,72);
   try{windows.addView(overlay,positioning);}
   catch(RuntimeException unavailable){hide();}
  }else if(expanded)render(root);
 }

 private void render(AccessibilityNodeInfo root){
  buttons.removeAllViews();
  NativeUi.button(buttons,expanded?"Hide controls":"Luma controls",()->{
   expanded=!expanded;
   refresh();
   if(!expanded&&overlay!=null)render(null);
  });
  if(!expanded||root==null)return;
  if(!lastAction.isEmpty())NativeUi.note(buttons,lastAction);
  NativeUi.button(buttons,"Refresh buttons",this::refresh);
  AccessibilityNodeInfo scrollable=findScrollable(root,new int[]{0});
  if(scrollable!=null){
   LinearLayout scroll=NativeUi.row(buttons);
   NativeUi.button(scroll,"Scroll up",()->activate(scrollable,AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD,"Scroll up"));
   NativeUi.button(scroll,"Scroll down",()->activate(scrollable,AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,"Scroll down"));
  }
  addActions(root,new int[]{0},new int[]{0});
 }

 private boolean sameWindow(AccessibilityNodeInfo node){
  return node!=null&&node.getWindowId()==displayedWindow
   &&displayedPackage.equals(String.valueOf(node.getPackageName()));
 }

 private AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo node,int[] visited){
  if(!sameWindow(node)||++visited[0]>200)return null;
  if(node.isVisibleToUser()&&node.isEnabled()&&node.isScrollable())return node;
  for(int i=0;i<node.getChildCount()&&visited[0]<200;i++){
   AccessibilityNodeInfo match=findScrollable(node.getChild(i),visited);
   if(match!=null)return match;
  }
  return null;
 }

 private void addActions(AccessibilityNodeInfo node,int[] added,int[] visited){
  if(node==null||added[0]>=5||++visited[0]>200)return;
  if(node.getWindowId()!=displayedWindow||!displayedPackage.equals(String.valueOf(node.getPackageName())))return;
  CharSequence label=node.getContentDescription();
  if(label==null||label.length()==0)label=node.getText();
  if(node.isVisibleToUser()&&node.isEnabled()&&node.isClickable()&&label!=null&&!node.isPassword()){
   added[0]++;
   String name=Chats.shorten(label.toString(),32);
   NativeUi.button(buttons,name,()->activate(node,AccessibilityNodeInfo.ACTION_CLICK,name));
  }
  for(int i=0;i<node.getChildCount()&&added[0]<5&&visited[0]<200;i++)
   addActions(node.getChild(i),added,visited);
 }

 private boolean canAct(AccessibilityNodeInfo node){
  AccessibilityNodeInfo root=getRootInActiveWindow();
  String name=permittedPackage(root);
  return !name.isEmpty()&&name.equals(displayedPackage)&&root.getWindowId()==displayedWindow
    &&node.refresh()&&node.isVisibleToUser()&&node.isEnabled()&&!node.isPassword()
    &&node.getWindowId()==displayedWindow&&Objects.equals(name,String.valueOf(node.getPackageName()));
 }

 private void activate(AccessibilityNodeInfo node,int action,String label){
  if(pulse!=null)return;
  if(!canAct(node)){
   lastAction="Control unavailable. Refresh and try again.";
   refresh();
   return;
  }
  Rect target=new Rect();
  node.getBoundsInScreen(target);
  ActionPulse indicator=new ActionPulse(target.centerX(),target.centerY());
  WindowManager.LayoutParams layout=new WindowManager.LayoutParams(
   WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,
   WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
   WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
   PixelFormat.TRANSLUCENT);
  try{
   windows.addView(indicator,layout);
   pulse=indicator;
  }catch(RuntimeException unavailable){
   lastAction="Could not show the touch indicator.";
   refresh();
   return;
  }
  ui.postDelayed(()->{
   if(pulse!=indicator)return;
   boolean performed=canAct(node)&&node.performAction(action);
   lastAction=(performed?"Last action · ":"Could not activate · ")+label;
   refresh();
  },100);
  ui.postDelayed(()->{if(pulse==indicator)removePulse();},550);
 }

 private final class ActionPulse extends View {
  private final int x,y;
  private final int[] location=new int[2];
  private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  private final long start=android.os.SystemClock.uptimeMillis();

  ActionPulse(int x,int y){
   super(ScreenControls.this);
   this.x=x;this.y=y;
   setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  @Override protected void onDraw(Canvas canvas){
   getLocationOnScreen(location);
   float progress=Math.min(1f,(android.os.SystemClock.uptimeMillis()-start)/550f);
   paint.setStyle(Paint.Style.STROKE);
   paint.setStrokeWidth(NativeUi.dp(this,3));
   paint.setColor(0xff32f1e0);
   paint.setAlpha((int)(255*(1f-progress)));
   canvas.drawCircle(x-location[0],y-location[1],NativeUi.dp(this,12+Math.round(22*progress)),paint);
   if(progress<1f)postInvalidateOnAnimation();
  }
 }

 private void removePulse(){
  ActionPulse active=pulse;
  pulse=null;
  if(active!=null&&active.isAttachedToWindow())windows.removeView(active);
 }

 private void hide(){
  removePulse();
  if(overlay!=null&&overlay.isAttachedToWindow())windows.removeView(overlay);
  overlay=null;
  expanded=false;
  displayedPackage="";
  displayedWindow=-1;
  lastAction="";
 }

 @Override public void onDestroy(){
  ui.removeCallbacksAndMessages(null);
  if(preferences!=null)preferences.unregisterOnSharedPreferenceChangeListener(preferencesChanged);
  hide();
  super.onDestroy();
 }
}
