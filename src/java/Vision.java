package app.a17.assistant;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.projection.MediaProjectionManager;
import android.os.*;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.Future;

public final class Vision extends Activity {
 static final String EMULATOR_FRAME="app.a17.assistant.EMULATOR_FRAME";
 private static final int CAMERA_PERMISSION=61, PHOTO=62, SCREEN=63, MIC_PERMISSION=64;
 private enum Source { NONE, CAMERA, PHOTO, SCREEN }
 private final Handler ui=new Handler(Looper.getMainLooper());
 private Source source=Source.NONE;
 private VisionCamera camera;
 private byte[] image,displayed;
 private ImageView preview;
 private TextView captureStatus,modelStatus,answer,coachStatus;
 private EditText question,goal;
 private Button install,stopShare,describe,startCoach,stopCoach,talk,resumeView;
 private OfflineDictation dictation;
 private TextView voiceStatus;
 private byte[] pinnedFrame,micFrame;
 private float pointX,pointY,micX,micY;
 private boolean waitingForMic;
 private Future<?> work;
 private int generation;
 private boolean foreground,watch;
 private long lastRequest;
 private Bitmap shown;

 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  camera=new VisionCamera(this,new VisionCamera.Result(){
   public void frame(byte[] jpeg){ui.post(()->{if(source==Source.CAMERA&&foreground)image=jpeg;});}
   public void error(String reason){ui.post(()->{if(source==Source.CAMERA){captureStatus.setText(reason);source=Source.NONE;}});}
  });
  LinearLayout body=NativeUi.page(this,"Live View",()->{stopCapture();finish();});
  LinearLayout capture=NativeUi.card(body,"Capture");
  LinearLayout inputs=NativeUi.row(capture);
  NativeUi.button(inputs,"Camera",this::openCamera);
  NativeUi.button(inputs,"Photo",this::choosePhoto);
  NativeUi.button(inputs,"Share screen",this::shareScreen);
  preview=new ImageView(this){
   @Override protected void onDraw(android.graphics.Canvas canvas){
    super.onDraw(canvas);
    if(pinnedFrame==null||shown==null)return;
    float[] point={pointX*shown.getWidth(),pointY*shown.getHeight()};
    getImageMatrix().mapPoints(point);
    android.graphics.Paint marker=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
    marker.setColor(0xff7de7ff);
    marker.setStyle(android.graphics.Paint.Style.STROKE);
    marker.setStrokeWidth(NativeUi.dp(this,2));
    canvas.drawCircle(point[0]+getPaddingLeft(),point[1]+getPaddingTop(),NativeUi.dp(this,11),marker);
   }
  };
  preview.setContentDescription("Camera or screen frame. Tap an area to point to it.");
  preview.setOnTouchListener((view,event)->{
   if(event.getActionMasked()==MotionEvent.ACTION_UP){pin(event.getX(),event.getY());return true;}
   return event.getActionMasked()==MotionEvent.ACTION_DOWN;
  });
  preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
  preview.setBackground(NativeUi.fill(preview,0xff090f17,13));
  preview.setVisibility(View.GONE);
  capture.addView(preview,new LinearLayout.LayoutParams(-1,NativeUi.dp(preview,235)));
  captureStatus=NativeUi.note(capture,"Choose a camera, photo, app, or screen.");
  stopShare=NativeUi.button(capture,"Stop capture",this::stopCapture);
  LinearLayout model=NativeUi.card(body,"Local model");
  modelStatus=NativeUi.note(model,"");
  install=NativeUi.button(model,PortableModels.included(this)?"Prepare bundled vision":"Download vision model",this::download);
  LinearLayout analysis=NativeUi.card(body,"Show & Tell");
  NativeUi.note(analysis,"Tap an area in the preview, then type or talk to ask about it.");
  resumeView=NativeUi.button(analysis,"Clear point",this::clearPoint);
  resumeView.setVisibility(View.GONE);
  question=field(analysis,"Ask about the frame","Describe what is visible and read important text.");
  LinearLayout actions=NativeUi.row(analysis);
  talk=NativeUi.button(actions,"Talk",this::toggleMic);
  describe=NativeUi.button(actions,"Describe",this::describePoint);
  voiceStatus=NativeUi.note(analysis,"");
  voiceStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  dictation=new OfflineDictation(this,new OfflineDictation.Listener(){
   public void onWords(String words){
    question.setText(words);
    question.setSelection(question.length());
    if(pinnedFrame!=null||micFrame==null)describePoint();
    else request((micX<0?"":"Answer about the selected area. ")+question.getText(),answer,micFrame,micX,micY);
    micFrame=null;
   }
   public void onStatus(String message,boolean running){
    voiceStatus.setText(message);
    talk.setText(running?"Cancel mic":"Talk");
   }
  });
  NativeUi.button(actions,"Stop analysis",()->cancelWork(true));
  answer=NativeUi.note(analysis,"");
  answer.setTextIsSelectable(true);
  answer.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  NativeUi.button(analysis,"Copy answer",()->NativeUi.copy(this,"Luma vision",answer.getText().toString()));
  NativeUi.button(analysis,"Ask coding assistant about this",()->{
   String observation=answer.getText().toString().trim();
   if(work!=null||observation.isEmpty()){Chats.toast(this,"Finish describing the frame first");return;}
   new AlertDialog.Builder(this).setTitle("Send observation to coding chat")
    .setMessage(Chats.clip(observation,700)).setNegativeButton("Cancel",null)
    .setPositiveButton("Add to draft",(dialog,which)->LumaBrowser.sendDraft(this,
     "Coding question about this screen. Vision observation (check against the source):\n"+Chats.clip(observation,700),true)).show();
  });
  LinearLayout coach=NativeUi.card(body,"Movement coach");
  goal=field(coach,"Your goal","");
  LinearLayout coachActions=NativeUi.row(coach);
  startCoach=NativeUi.button(coachActions,"Suggest next moves",this::coach);
  stopCoach=NativeUi.button(coachActions,"Stop coach",this::stopCoach);
  coachStatus=NativeUi.note(coach,"Get one suggestion at a time.");
  coachStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  NativeUi.button(coach,"Floating hints",this::floating);
  byte[] frame=getIntent().getByteArrayExtra(EMULATOR_FRAME);
  if(frame!=null&&frame.length>0&&frame.length<=450000){
   setSource(Source.PHOTO);
   image=frame;
   photoLabel="Emulator frame";
   showFrame(image);
  }
 }

 private EditText field(LinearLayout box,String hint,String initial){
  EditText edit=new EditText(this);
  edit.setHint(hint);edit.setText(initial);
  edit.setTextColor(-1);edit.setHintTextColor(0xffb9c8df);
  edit.setMaxLines(3);
  edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(400)});
  box.addView(edit,new LinearLayout.LayoutParams(-1,-2));
  return edit;
 }
 private boolean waitingForOverlayPermission;
 private int photoGeneration;
 private String photoLabel="Photo loaded";
 private void setSource(Source next){
  if(source==Source.CAMERA&&next!=Source.CAMERA)camera.stop();
  if(ScreenVision.sharing&&next!=Source.SCREEN)stopService(new Intent(this,ScreenVision.class));
  if(source!=next){photoGeneration++;cancelWork(false);clearPoint();image=null;showFrame(null);stopCoach();}
  source=next;
 }
 private void openCamera(){
  if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.CAMERA},CAMERA_PERMISSION);return;
  }
  setSource(Source.CAMERA);
  int rotation=getWindowManager().getDefaultDisplay().getRotation();
  camera.start(rotation*90);
  captureStatus.setText("Opening camera…");
 }
 private void choosePhoto(){
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
  try{startActivityForResult(intent,PHOTO);}catch(RuntimeException e){Chats.toast(this,"No photo picker available");}
 }
 private void shareScreen(){
  if(ScreenVision.sharing){setSource(Source.SCREEN);return;}
  MediaProjectionManager manager=getSystemService(MediaProjectionManager.class);
  try{startActivityForResult(manager.createScreenCaptureIntent(),SCREEN);}
  catch(RuntimeException e){Chats.toast(this,"Screen picker unavailable");}
 }
 private void stopCapture(){
  setSource(Source.NONE);
  stopService(new Intent(this,ScreenVision.class));
  captureStatus.setText("Capture stopped");
 }
 private void download(){
  if(LocalVision.ready(this)||LocalVision.downloading)return;
  if(PortableModels.included(this)){LocalVision.download(this);return;}
  new AlertDialog.Builder(this).setTitle("Download local vision model?")
    .setMessage("The model and projector use 1.38 GB. Vision answers run locally after installation.")
    .setNegativeButton("Cancel",null).setPositiveButton("Download",(d,i)->LocalVision.download(this)).show();
 }
 private void floating(){
  if(android.provider.Settings.canDrawOverlays(this)){FloatWindow.show(this);FloatWindow.onCoachChanged();return;}
  try{waitingForOverlayPermission=true;startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}
  catch(RuntimeException e){waitingForOverlayPermission=false;Chats.toast(this,"Enable Display over other apps in Android Settings");}
 }
 private void coach(){
  String task=goal.getText().toString().trim();
  if(task.isEmpty()){goal.setError("Enter a goal");return;}
  if(!LocalVision.ready(this)){download();return;}
  cancelWork(false);
  if(source==Source.SCREEN&&ScreenVision.sharing){
   Coach.start(this,task);
   if(android.provider.Settings.canDrawOverlays(this)){FloatWindow.show(this);FloatWindow.onCoachChanged();}
  }else if(source==Source.CAMERA&&image!=null){
   watch=true;
   request(Coach.prompt(task),coachStatus);
  }else Chats.toast(this,"Start the camera or share a screen");
 }
 private void stopCoach(){
  if(watch)cancelWork(false);
  watch=false;
  if(Coach.active())Coach.stop();
  if(coachStatus!=null)coachStatus.setText("Coach stopped");
 }
 private void pin(float x,float y){
  if(shown==null||displayed==null)return;
  android.graphics.Matrix inverse=new android.graphics.Matrix();
  if(!preview.getImageMatrix().invert(inverse))return;
  float[] point={x-preview.getPaddingLeft(),y-preview.getPaddingTop()};
  inverse.mapPoints(point);
  if(point[0]<0||point[1]<0||point[0]>=shown.getWidth()||point[1]>=shown.getHeight())return;
  pointX=point[0]/shown.getWidth();
  pointY=point[1]/shown.getHeight();
  pinnedFrame=displayed;
  resumeView.setVisibility(View.VISIBLE);
  captureStatus.setText("Point selected · preview paused");
  preview.invalidate();
 }

 private void clearPoint(){
  pinnedFrame=null;
  resumeView.setVisibility(View.GONE);
  preview.invalidate();
 }

 private void toggleMic(){
  if(dictation.listening()){
   dictation.stop();micFrame=null;talk.setText("Talk");voiceStatus.setText("Microphone stopped");return;
  }
  micFrame=pinnedFrame!=null?pinnedFrame:displayed;
  micX=pinnedFrame==null?-1:pointX;
  micY=pinnedFrame==null?-1:pointY;
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
   waitingForMic=true;
   requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC_PERMISSION);return;
  }
  dictation.start();
 }

 private void describePoint(){
  byte[] frame=pinnedFrame;
  if(frame==null){request(question.getText().toString(),answer);return;}
  String prompt="Answer about the area selected in the frame. "+question.getText().toString().trim();
  request(prompt,answer,frame,pointX,pointY);
 }

 private static byte[] crop(byte[] frame,float x,float y)throws IOException{
  Bitmap original=BitmapFactory.decodeByteArray(frame,0,frame.length);
  if(original==null)throw new IOException("Frame unavailable");
  Bitmap region=null;
  try{
   int width=Math.max(1,original.getWidth()/2),height=Math.max(1,original.getHeight()/2);
   int left=Math.max(0,Math.min(original.getWidth()-width,Math.round(x*original.getWidth()-width/2f)));
   int top=Math.max(0,Math.min(original.getHeight()-height,Math.round(y*original.getHeight()-height/2f)));
   region=Bitmap.createBitmap(original,left,top,width,height);
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   if(!region.compress(Bitmap.CompressFormat.JPEG,88,data))throw new IOException("Could not crop frame");
   return data.toByteArray();
  }finally{
   if(region!=null&&region!=original)region.recycle();
   original.recycle();
  }
 }

 private void request(String prompt,TextView output){
  request(prompt,output,source==Source.SCREEN?ScreenVision.latest:image,-1,-1);
 }

 private void request(String prompt,TextView output,byte[] bytes,float x,float y){
  if(work!=null||prompt.trim().isEmpty())return;
  if(Coach.active()){Chats.toast(this,"Stop the screen coach first");return;}
  if(bytes==null){Chats.toast(this,"Capture a frame first");return;}
  if(!LocalVision.ready(this)){download();return;}
  output.setText("Describing frame offline…");
  lastRequest=SystemClock.elapsedRealtime();
  int ticket=++generation;
  work=MainActivity.worker.submit(()->{
   String result;
   try{
    byte[] frame=x<0?bytes:crop(bytes,x,y);
    String jpeg="data:image/jpeg;base64,"+Base64.encodeToString(frame,Base64.NO_WRAP);
    result=LocalVision.infer(this,jpeg,prompt);
   }catch(Exception e){result="Local vision could not finish. Check available memory and try again.";}
   String text=result;
   ui.post(()->{if(ticket!=generation||isDestroyed())return;work=null;output.setText(text);});
  });
 }
 private void cancelWork(boolean report){
  generation++;
  if(work!=null){work.cancel(true);LocalVision.release();}
  work=null;
  if(report){watch=false;answer.setText("Analysis stopped");}
 }
 private void showFrame(byte[] data){
  if(displayed==data)return;
  displayed=data;
  Bitmap old=shown;
  shown=data==null?null:BitmapFactory.decodeByteArray(data,0,data.length);
  preview.setImageBitmap(shown);
  preview.setVisibility(shown==null?View.GONE:View.VISIBLE);
  if(old!=null)old.recycle();
 }
 private final Runnable update=new Runnable(){public void run(){
  if(!foreground)return;
  if(ScreenVision.sharing&&source==Source.NONE)source=Source.SCREEN;
  if(pinnedFrame!=null)captureStatus.setText("Point selected · preview paused");
  else if(source==Source.SCREEN){captureStatus.setText(ScreenVision.status);showFrame(ScreenVision.latest);}
  else if(source==Source.CAMERA&&image!=null){captureStatus.setText("Camera on");showFrame(image);}
  else if(source==Source.PHOTO&&image!=null){captureStatus.setText(photoLabel);showFrame(image);}
  boolean ready=LocalVision.ready(Vision.this);
  modelStatus.setText(ready?"Vision model ready · offline":
    LocalVision.downloadStatus.isEmpty()?(PortableModels.included(Vision.this)?"Prepare the bundled vision model to describe frames.":"1.38 GB download required for descriptions and coaching."):LocalVision.downloadStatus);
  install.setEnabled(!ready&&!LocalVision.downloading);
  stopShare.setEnabled(source!=Source.NONE||ScreenVision.sharing);
  boolean hasFrame=pinnedFrame!=null||(source==Source.SCREEN?ScreenVision.latest!=null:image!=null);
  describe.setEnabled(ready&&work==null&&!Coach.active()&&hasFrame);
  talk.setEnabled(dictation.listening()||ready&&work==null&&!Coach.active()&&hasFrame);
  if(Coach.active())coachStatus.setText(Coach.text());
  stopCoach.setEnabled(watch||Coach.active());
  startCoach.setEnabled(ready&&!watch&&!Coach.active()&&(source==Source.SCREEN?ScreenVision.sharing:source==Source.CAMERA&&image!=null));
  if(watch&&source==Source.CAMERA&&work==null&&SystemClock.elapsedRealtime()-lastRequest>15000)
   request(Coach.prompt(goal.getText().toString()),coachStatus);
  ui.postDelayed(this,650);
 }};
 @Override protected void onResume(){
  super.onResume();foreground=true;ui.post(update);
  if(waitingForOverlayPermission){
   waitingForOverlayPermission=false;
   if(android.provider.Settings.canDrawOverlays(this))floating();
   else Chats.toast(this,"Display over other apps permission was not granted");
  }
 }
 @Override protected void onPause(){
  foreground=false;ui.removeCallbacks(update);
  if(dictation.listening()){dictation.stop();talk.setText("Talk");voiceStatus.setText("Microphone stopped");}
  if(!waitingForMic)micFrame=null;
  if(source==Source.CAMERA){camera.stop();source=Source.NONE;clearPoint();image=null;showFrame(null);stopCoach();}
  super.onPause();
 }
 @Override public void onRequestPermissionsResult(int code,String[] names,int[] grants){
  super.onRequestPermissionsResult(code,names,grants);
  if(code==MIC_PERMISSION){
   waitingForMic=false;
   if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)dictation.start();
   else{micFrame=null;voiceStatus.setText("Microphone permission was not granted.");}
   return;
  }
  if(code!=CAMERA_PERMISSION)return;
  if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)openCamera();
  else captureStatus.setText("Camera permission was not granted");
 }
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(result!=RESULT_OK||data==null){
   if(code==SCREEN)Chats.toast(this,"Screen sharing was canceled");
   return;
  }
  if(code==SCREEN){
   setSource(Source.SCREEN);
   captureStatus.setText("Starting screen sharing…");
   try{startForegroundService(new Intent(this,ScreenVision.class).setAction(ScreenVision.START).putExtra("consent",data));}
   catch(RuntimeException e){setSource(Source.NONE);captureStatus.setText("Screen sharing could not start");}
  }else if(code==PHOTO&&data.getData()!=null){
   setSource(Source.PHOTO);
   android.net.Uri uri=data.getData();
   photoLabel="Photo loaded";
   clearPoint();
   int ticket=++photoGeneration;cancelWork(false);image=null;showFrame(null);captureStatus.setText("Opening photo…");
   new Thread(()->loadPhoto(uri,ticket),"Luma photo").start();
  }
 }
 private void loadPhoto(android.net.Uri uri,int ticket){
  try{
   BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
   try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opts);}
   opts.inSampleSize=1;
   while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>1000)opts.inSampleSize*=2;
   opts.inJustDecodeBounds=false;
   Bitmap bitmap;
   try(InputStream in=getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,opts);}
   if(bitmap==null)throw new IOException();
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   bitmap.compress(Bitmap.CompressFormat.JPEG,82,out);
   bitmap.recycle();
   byte[] jpeg=out.toByteArray();
   ui.post(()->{if(ticket==photoGeneration&&source==Source.PHOTO&&!isDestroyed())image=jpeg;});
  }catch(Exception e){ui.post(()->{if(ticket==photoGeneration&&!isDestroyed()&&source==Source.PHOTO){source=Source.NONE;captureStatus.setText("Could not read that photo");}});}
 }
 @Override protected void onDestroy(){
  ui.removeCallbacks(update);
  camera.stop();
  cancelWork(false);
  showFrame(null);
  super.onDestroy();
 }
}
