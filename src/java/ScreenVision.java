package app.a17.assistant;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

public final class ScreenVision extends Service {
 static final String START="app.a17.assistant.vision.START";
 static final String STOP="app.a17.assistant.vision.STOP";
 static volatile boolean sharing;
 static volatile byte[] latest;
 static volatile String status="Screen sharing is off";
 private HandlerThread captureThread;
 private Handler capture;
 private MediaProjection projection;
 private VirtualDisplay display;
 private ImageReader reader;
 private long lastFrame;

 @Override public IBinder onBind(Intent intent){return null;}

 @Override public int onStartCommand(Intent intent,int flags,int id){
  if(intent!=null&&Coach.STOP.equals(intent.getAction())){Coach.stop();return START_NOT_STICKY;}
  if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
  if(!START.equals(intent.getAction())||sharing)return START_NOT_STICKY;
  Intent consent=Build.VERSION.SDK_INT>=33?intent.getParcelableExtra("consent",Intent.class):intent.getParcelableExtra("consent");
  if(consent==null){stopSelf();return START_NOT_STICKY;}
  try {
   NotificationManager notifications=getSystemService(NotificationManager.class);
   notifications.createNotificationChannel(new NotificationChannel("luma_capture","Screen sharing",NotificationManager.IMPORTANCE_LOW));
   PendingIntent stop=PendingIntent.getService(this,42,new Intent(this,ScreenVision.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent show=PendingIntent.getActivity(this,43,new Intent(this,Vision.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE);
   Notification notice=new Notification.Builder(this,"luma_capture").setSmallIcon(android.R.drawable.ic_menu_camera)
     .setContentTitle("Luma is sharing your screen").setContentText("Tap to view. Stop sharing whenever you like.")
     .setContentIntent(show).setOngoing(true).addAction(new Notification.Action.Builder(null,"Stop sharing",stop).build()).build();
   startForeground(432,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
   captureThread=new HandlerThread("Luma screen frames");
   captureThread.start();
   capture=new Handler(captureThread.getLooper());
   Handler main=new Handler(getMainLooper());
   projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,consent);
   projection.registerCallback(new MediaProjection.Callback(){
    @Override public void onStop(){stopSelf();}
    @Override public void onCapturedContentResize(int width,int height){
     if(display==null)return;
     try { resize(width,height); }
     catch(Exception e){status="Screen resizing failed";stopSelf();}
    }
   },main);
   DisplayMetrics metrics=getResources().getDisplayMetrics();
   Rect bounds=Build.VERSION.SDK_INT>=30?getSystemService(android.view.WindowManager.class).getMaximumWindowMetrics().getBounds():new Rect(0,0,metrics.widthPixels,metrics.heightPixels);
   int[] size=dimensions(bounds.width(),bounds.height());
   reader=newReader(size[0],size[1]);
   display=projection.createVirtualDisplay("Luma vision",size[0],size[1],metrics.densityDpi,
      DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,capture);
   sharing=true;
   status="Waiting for the first frame";
  }catch(Exception e){status="Could not start screen sharing. Try the Android picker again.";stopSelf();}
  return START_NOT_STICKY;
 }
 static int[] dimensions(int width,int height){
  if(width<1||height<1)throw new IllegalArgumentException();
  double factor=Math.min(1,860.0/Math.max(width,height));
  return new int[]{Math.max(1,(int)(width*factor)),Math.max(1,(int)(height*factor))};
 }
 private ImageReader newReader(int width,int height){
  ImageReader result=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,2);
  result.setOnImageAvailableListener(this::frame,capture);
  return result;
 }
 private void resize(int width,int height){
  int[] size=dimensions(width,height);
  if(reader.getWidth()==size[0]&&reader.getHeight()==size[1])return;
  ImageReader previous=reader;
  ImageReader updated=newReader(size[0],size[1]);
  try{
   display.resize(size[0],size[1],getResources().getDisplayMetrics().densityDpi);
   display.setSurface(updated.getSurface());
   reader=updated;
  }catch(RuntimeException e){updated.close();throw e;}
  capture.post(previous::close);
 }
 private void frame(ImageReader source){
  try(Image image=source.acquireLatestImage()){
   long now=SystemClock.elapsedRealtime();
   if(image==null||!sharing||now-lastFrame<650)return;
   lastFrame=now;
   Bitmap bitmap=rgbaImage(image);
   ByteArrayOutputStream out=new ByteArrayOutputStream();
   bitmap.compress(Bitmap.CompressFormat.JPEG,80,out);
   bitmap.recycle();
   if(sharing){latest=out.toByteArray();Coach.frameArrived(now);status="Screen sharing is on";}
  }catch(RuntimeException e){if(sharing)status="Waiting for a screen frame";}
 }
 private Bitmap rgbaImage(Image image){
  int w=image.getWidth(),h=image.getHeight();
  Image.Plane plane=image.getPlanes()[0];
  int rowStride=plane.getRowStride();
  ByteBuffer pixels=plane.getBuffer();
  // Android may omit the unused padding at the end of the last row.
  ByteBuffer packed=ByteBuffer.allocate(w*h*4);
  byte[] row=new byte[w*4];
  for(int y=0;y<h;y++){
   pixels.position(y*rowStride);
   pixels.get(row);
   packed.put(row);
  }
  packed.flip();
  Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
  bitmap.copyPixelsFromBuffer(packed);
  return bitmap;
 }
 @Override public void onDestroy(){
  sharing=false;
  Coach.stop();
  latest=null;
  if(status.equals("Screen sharing is on")||status.equals("Waiting for the first frame"))status="Screen sharing is off";
  if(display!=null)display.release();
  if(projection!=null)projection.stop();
  if(reader!=null&&capture!=null){ImageReader closing=reader;capture.post(closing::close);}
  if(captureThread!=null)captureThread.quitSafely();
  stopForeground(STOP_FOREGROUND_REMOVE);
  super.onDestroy();
 }
}
