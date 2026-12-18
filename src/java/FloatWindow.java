package app.a17.assistant;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
final class FloatWindow extends LinearLayout {
 static FloatWindow current;
 private static String termuxStatus="";
 static void termuxUpdate(String status){
  termuxStatus=status;
  FloatWindow f=current;
  if(f!=null&&!f.held&&(f.page==1||f.page==4))f.render(f.page);
 }
 static void onCoachChanged(){
  FloatWindow f=current;if(f==null||f.held)return;
  if(f.page==6)f.render(Coach.active()?6:1);else if(f.page==0)f.position();
 }
 static boolean showing(){return current!=null;}
 static void progress(){
  FloatWindow f=current;
  if(f!=null&&f.page==4&&f.handoff&&FloatHandoff.ownsComposer())f.refreshText();
 }
 // There is no separate floater inference session.
 static boolean isBusy(){return false;}
 static boolean show(Context c){
  if(showing())return true;
  try{
   Context a=c.getApplicationContext();
   if(!android.provider.Settings.canDrawOverlays(a))return false;
   if(Build.VERSION.SDK_INT>=30)a=a.createDisplayContext(c.getDisplay()).createWindowContext(2038,null);
   FloatWindow f=new FloatWindow(a);f.wm.addView(f,f.lp);current=f;return true;
  }catch(Exception e){return false;}
 }
 static void hide(){
  FloatWindow f=current;if(f==null)return;
  if(f.handoff)FloatHandoff.close(f.getContext());
  Coach.stop();
  detachWindow(f);
 }
 static void rest(){
  FloatWindow f=current;
  if(f!=null&&f.handoff)detachWindow(f);
 }
 private static void detachWindow(FloatWindow f){
  current=null;
  f.render(0);
  f.orb.removeCallbacks(f.hold);f.drop();
  try{f.wm.removeViewImmediate(f);}catch(Exception ignored){}
 }
 final WindowManager wm;
 final SharedPreferences prefs;
 final WindowManager.LayoutParams lp;
 final ImageButton orb;
 final LinearLayout panel;
 final ScrollView sc;
 final EditText input;
 final TextView answer,coachHint;
 TextView target;
 int page,mode,x,y,oldPage;
 boolean held,over,moved,handoff,syncing,expanded;
 float startX,startY;
 static final String[] modes={"Ask","Code","Plan","Edit"};
 static final String[] prompts={"Answer concisely. ","Write a short working code example with a test. ","Give numbered steps and a way to verify success. Do not claim actions were performed. ",""};
 int dp(int n){return Chats.dp(this,n);}
 boolean opt(String k){return prefs.getBoolean(k,false);}
 int size(){return dp(opt("large")?76:60);}
 int font(){return opt("text")?19:15;}
 GradientDrawable bg(int color,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));g.setStroke(dp(1),0xff476681);return g;
 }
 WindowManager.LayoutParams window(int flags){
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,2038,flags,android.graphics.PixelFormat.TRANSLUCENT);
  p.gravity=Gravity.TOP|Gravity.LEFT;p.softInputMode=16;return p;
 }
 FloatWindow(Context a){
  super(a);wm=(WindowManager)a.getSystemService("window");prefs=a.getSharedPreferences("luma_orb",0);
  setOrientation(VERTICAL);lp=window(40);x=prefs.getInt("x",dp(16));y=prefs.getInt("y",dp(110));
  orb=new ImageButton(a);orb.setScaleType(ImageView.ScaleType.FIT_CENTER);
  orb.setImageResource(getResources().getIdentifier("luma","drawable",a.getPackageName()));
  orb.setBackground(bg(0xff11263b,60));orb.setPadding(dp(5),dp(5),dp(5),dp(5));
  orb.setOnClickListener(new OnClickListener(){public void onClick(View v){render(page==0?1:0);}});
  orb.setOnTouchListener(new OnTouchListener(){public boolean onTouch(View v,MotionEvent e){return touch(e);}});
  addView(orb,size(),size());
  coachHint=new TextView(a);coachHint.setTextColor(-1);coachHint.setTextSize(font());
  coachHint.setMaxLines(3);coachHint.setEllipsize(android.text.TextUtils.TruncateAt.END);
  coachHint.setPadding(dp(9),dp(6),dp(9),dp(6));coachHint.setBackground(bg(0xff162e41,16));
  coachHint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  coachHint.setOnClickListener(v->render(6));coachHint.setVisibility(GONE);
  addView(coachHint,new LinearLayout.LayoutParams(-1,-2));
  panel=new LinearLayout(a);panel.setOrientation(VERTICAL);panel.setPadding(dp(10),dp(8),dp(10),dp(10));
  sc=new ScrollView(a);sc.setBackground(bg(0xff0d192b,23));sc.addView(panel);addView(sc);sc.setVisibility(GONE);
  input=new EditText(a);
  input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1600)});
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence text,int start,int count,int after){}
   public void onTextChanged(CharSequence text,int start,int before,int count){}
   public void afterTextChanged(android.text.Editable text){
    MainActivity main=FloatHandoff.chat();
    if(!syncing&&FloatHandoff.ownsComposer()&&main!=null&&!text.toString().contentEquals(main.input.getText())){
     main.input.setText(text.toString());
     main.input.setSelection(main.input.length());
    }
   }
  });
  input.setMaxLines(4);input.setMinHeight(dp(50));input.setTextColor(-1);input.setHintTextColor(0xffb7c9de);
  answer=new TextView(a);answer.setTextColor(-1);answer.setTextIsSelectable(true);answer.setAccessibilityLiveRegion(1);
  position();
 }
 void position(){
  android.util.DisplayMetrics m=getResources().getDisplayMetrics();
  boolean pin=page==0&&!held&&Coach.active();
  int w=page==0&&!pin?size():Math.min(dp(pin?238:340),m.widthPixels-dp(16));
  coachHint.setVisibility(pin?VISIBLE:GONE);
  int hintHeight=0;
  if(pin){
   String next=Coach.text();
   if(!next.contentEquals(coachHint.getText()))coachHint.setText(next);
   coachHint.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(dp(98),MeasureSpec.AT_MOST));
   hintHeight=coachHint.getMeasuredHeight();
  }
  int h=Math.max(dp(90),m.heightPixels-size()-dp(106));
  sc.measure(MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(h,MeasureSpec.AT_MOST));
  int ph=page==0?0:Math.min(h,sc.getMeasuredHeight());
  sc.setLayoutParams(new LinearLayout.LayoutParams(w,ph));
  lp.width=w;lp.height=size()+ph+hintHeight;lp.flags=page==4?32:40;
  lp.x=Math.max(0,Math.min(x,m.widthPixels-w));lp.y=Math.max(0,Math.min(y,m.heightPixels-lp.height-dp(70)));
  orb.setContentDescription(page==0?"Open Luma menu. Hold and drag to move or remove":"Minimize Luma. Hold and drag to remove");
  if(current==this)try{wm.updateViewLayout(this,lp);}catch(Exception ignored){hide();}
 }
 protected void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);position();}
 void drop(){
  if(target!=null)try{wm.removeViewImmediate(target);}catch(Exception ignored){}
  target=null;held=over=false;
 }
 final Runnable hold=new Runnable(){public void run(){
  if(current!=FloatWindow.this)return;
  held=true;oldPage=page;x=lp.x;y=lp.y;render(0);
  orb.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
  target=new TextView(getContext());target.setText("×");target.setTextSize(42);target.setGravity(Gravity.CENTER);target.setTextColor(-1);
  target.setBackground(bg(0xff862d47,60));target.setContentDescription("Drop here to close and cancel");
  WindowManager.LayoutParams t=window(56);t.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;t.y=dp(38);t.width=t.height=dp(88);
  try{wm.addView(target,t);orb.announceForAccessibility("Drag to the bottom center to close and cancel");}catch(Exception ex){target=null;}
 }};
 boolean hit(float a,float b){
  if(target==null||target.getWidth()==0)return false;
  int[] pt=new int[2];target.getLocationOnScreen(pt);return within(a,b,pt[0]+target.getWidth()/2,pt[1]+target.getHeight()/2,dp(60));
 }
 boolean touch(MotionEvent e){
  int k=e.getActionMasked();float a=e.getRawX(),b=e.getRawY();
  if(k==0){startX=a;startY=b;moved=false;orb.postDelayed(hold,ViewConfiguration.getLongPressTimeout());}
  if(k==2){
   if(Math.hypot(a-startX,b-startY)>ViewConfiguration.get(getContext()).getScaledTouchSlop()){moved=true;orb.removeCallbacks(hold);}
   if(held){
    x=(int)a-size()/2;y=(int)b-size()/2;position();
    boolean inside=hit(a,b);
    if(over!=inside){over=inside;target.setBackground(bg(over?0xffe53650:0xff862d47,60));if(over)orb.performHapticFeedback(0);}
   }
  }
  if(k==1||k==3){
   orb.removeCallbacks(hold);
   if(held){
    boolean remove=k==1&&hit(a,b);drop();
    if(remove){hide();return true;}
    x=lp.x;y=lp.y;prefs.edit().putInt("x",x).putInt("y",y).apply();render(oldPage);
   }else if(k==1&&!moved)orb.performClick();
  }
  return true;
 }
 void bubble(ViewGroup parent,String text,final int id){
  Button b=Chats.button(getContext(),text,new OnClickListener(){public void onClick(View v){act(id);}});
  b.setMinimumWidth(0);b.setMinWidth(0);b.setTextSize(font());b.setTextColor(id==9?0xffffb4bf:0xffcdf5ff);
  b.setBackground(bg(id==9?0xff462338:0xff1a324c,28));
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(parent==panel?-1:0,-2,parent==panel?0:1);p.setMargins(dp(3),dp(3),dp(3),dp(3));parent.addView(b,p);
 }
 LinearLayout row(){LinearLayout l=new LinearLayout(getContext());panel.addView(l);return l;}
 void pair(String a,int i,String b,int j){LinearLayout r=row();bubble(r,a,i);bubble(r,b,j);}
 void render(int next){
  boolean restoreInput=page==4&&next==4&&input.hasFocus();
  int selectionStart=restoreInput?input.getSelectionStart():-1;
  int selectionEnd=restoreInput?input.getSelectionEnd():-1;
  int previousScroll=sc.getScrollY();
  if(page==4&&next!=4)((android.view.inputmethod.InputMethodManager)getContext().getSystemService("input_method")).hideSoftInputFromWindow(getWindowToken(),0);
  page=next;panel.removeAllViews();sc.setVisibility(page==0?GONE:VISIBLE);
  if(page!=0){
   String title=page==1?"Luma":page==2?"Chat mode":page==3?"Settings":page==4?modes[mode]:page==6?"Vision coach":"Accessibility";
   if(page==1)pair("Minimize",0,"Settings",3);else pair("‹ Back",8,"Minimize",0);
   TextView t=new TextView(getContext());t.setText(page==1?"Hold the orb to move or remove":title);t.setTextSize(font());t.setGravity(Gravity.CENTER);t.setTextColor(0xffbcd3eb);t.setPadding(0,dp(7),0,dp(7));panel.addView(t);
   if(page==1){
    pair(busy()?"Working…":"Chat",4,"Modes",2);pair("Open app",6,"Special modes",21);if(Coach.active())bubble(panel,"Vision coach",23);bubble(panel,"×  Close & cancel",9);
    if(!termuxStatus.isEmpty()){TextView status=new TextView(getContext());status.setText(termuxStatus);status.setTextColor(-1);status.setTextSize(font());panel.addView(status);}
    if(TermuxPage.agentActive())bubble(panel,"Stop Termux planning",28);
   }else if(page==2){
    pair("Ask",10,"Code",11);pair("Plan",12,"Edit",13);
   }else if(page==3){
    bubble(panel,"Accessibility",5);bubble(panel,"Reset position",16);bubble(panel,"Android app settings",17);
   }else if(page==6){
    TextView tip=new TextView(getContext());tip.setText(Coach.text());tip.setTextColor(-1);
    tip.setTextSize(font());tip.setTextIsSelectable(true);panel.addView(tip);
    pair("Live vision",22,"Stop coach",24);
   }else if(page==5){
    bubble(panel,"Large orb · "+(opt("large")?"On":"Off"),14);bubble(panel,"Large text · "+(opt("text")?"On":"Off"),15);
   }else{
    if(!FloatHandoff.ownsComposer()){
     TextView rest=new TextView(getContext());
     rest.setText("Chat is resting here. Minimize Luma to continue in the floater.");
     rest.setTextColor(-1);panel.addView(rest);bubble(panel,"Open Luma",6);
    }else{
     refreshText();
     input.setTextSize(font());answer.setTextSize(font());input.setHint(modes[mode]+" offline");
     input.setMaxLines(expanded?10:4);
     panel.addView(input);pair(expanded?"Shrink input":"Expand input",25,"Model settings",26);
     pair("Paste",20,busy()?"Stop":"Send",19);pair("Clear draft",18,"× Exit",9);
     pair("Open Luma",6,"Live vision",22);
     bubble(panel,"Open Termux",27);
     if(!termuxStatus.isEmpty()){TextView status=new TextView(getContext());status.setText(termuxStatus);status.setTextColor(-1);status.setTextSize(font());panel.addView(status);}
     if(TermuxPage.agentActive())bubble(panel,"Stop Termux planning",28);
     if(answer.length()>0){panel.addView(answer);if(!busy())panel.addView(Chats.copy(answer));}
    }
   }
   if(restoreInput&&input.getParent()==panel){
    input.requestFocus();
    int length=input.length();
    if(selectionStart>=0&&selectionEnd>=0)input.setSelection(Math.min(selectionStart,length),Math.min(selectionEnd,length));
    sc.post(()->sc.scrollTo(0,previousScroll));
   }else sc.scrollTo(0,0);
   sc.announceForAccessibility(title);
  }
  position();
 }
 static int parentPage(int page,boolean direct){return page==5?3:page==4&&!direct?2:page==1?0:1;}
 static boolean within(float x,float y,float cx,float cy,int radius){return Math.hypot(x-cx,y-cy)<=radius;}
 boolean direct;
 void act(int id){
  if(id==28){TermuxPage.stopCurrent();return;}
  if(id==27){TermuxPage.open(getContext(),"");render(0);return;}
  if(id==25){expanded=!expanded;render(4);return;}
  if(id==26){Chats.toast(getContext(),"Open Luma settings to choose a model");act(6);return;}
  if(id==24){Coach.stop();render(1);return;}if(id==23){render(6);return;}
  if(id==22){Chats.vision(getContext());render(0);return;}if(id==20){input.requestFocus();input.onTextContextMenuItem(android.R.id.paste);return;}if(id==9){hide();return;}
  if(id==8){render(parentPage(page,direct));return;}
  if(id==21){SpecialModes.open(getContext());render(0);return;}
  if(id==6||id==17){
   Context a=getContext();
   try{
    Intent i=id==6?new Intent(a,MainActivity.class):new Intent("android.settings.APPLICATION_DETAILS_SETTINGS",android.net.Uri.parse("package:"+a.getPackageName()));
    a.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));render(0);
   }catch(Exception e){Chats.toast(a,"Could not open this screen");}return;
  }
  if(id>=10&&id<=13){if(busy()){Chats.toast(getContext(),"Stop the current reply before changing modes");return;}mode=id-10;direct=false;render(4);return;}
  if(id==14||id==15){
   String k=id==14?"large":"text";prefs.edit().putBoolean(k,!opt(k)).apply();orb.setLayoutParams(new LinearLayout.LayoutParams(size(),size()));render(5);return;
  }
  if(id==16){x=dp(16);y=dp(110);prefs.edit().putInt("x",x).putInt("y",y).apply();position();return;}
  if(id==18){if(FloatHandoff.ownsComposer())input.setText("");return;}
  if(id==19){
   MainActivity main=FloatHandoff.chat();
   if(!FloatHandoff.ownsComposer()||main==null)return;
   if(busy())Chats.halt(main,true);
   else ask(main);
   return;
  }
  if(id==4)direct=true;render(id);
 }
 public boolean dispatchKeyEvent(KeyEvent e){
  if(e.getKeyCode()==KeyEvent.KEYCODE_BACK&&page!=0){if(e.getAction()==1)act(page==1?0:8);return true;}
  return super.dispatchKeyEvent(e);
 }
 static void syncChat(){
  FloatWindow floater=current;
  if(floater!=null&&floater.handoff&&!floater.held&&(floater.page==1||floater.page==4)){
   floater.render(floater.page);
  }
 }

 private boolean busy(){
  MainActivity main=FloatHandoff.chat();
  return main!=null&&main.live.active!=null;
 }

 private void refreshText(){
  MainActivity main=FloatHandoff.chat();
  if(main==null)return;
  String draft=main.input.getText().toString();
  if(!draft.contentEquals(input.getText())){
   syncing=true;
   try{input.setText(draft);input.setSelection(input.length());}
   finally{syncing=false;}
  }
  Chats.Job job=main.live.active;
  if(job!=null){
   answer.setText(main.getPreferences(0).getBoolean("progress_summary",true)
    ?"Goal · "+job.goal+"\n"+(job.previousPhase.isEmpty()?"":"• "+job.previousPhase+"\n")+"• "+job.phase
    :"Working…");
   return;
  }
  org.json.JSONObject turn=main.turns.optJSONObject(main.turns.length()-1);
  answer.setText(turn==null?"":turn.optString("luma"));
 }

 private void ask(MainActivity main){
  String question=input.getText().toString().trim();
  if(question.isEmpty()){input.setError("Enter a message");return;}
  if(main.working||!main.pendingSteps.isEmpty()){Chats.toast(getContext(),"Finish the current action first");return;}
  OnDevice engine=MainActivity.engine;
  if(engine==null||!engine.ready()){Chats.toast(getContext(),"Open Luma and download a model first");return;}
  String prompt=mode==0?question:mode==3?"Polish this text while preserving its meaning:\n"+question:prompts[mode]+question;
  if(prompt.length()>1600){input.setError("Shorten the message to fit the current mode");return;}
  main.queuedChat(prompt);
 }
}
