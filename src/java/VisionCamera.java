package app.a17.assistant;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.*;
import android.hardware.camera2.*;
import android.media.*;
import android.os.*;
import android.view.Surface;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.*;

final class VisionCamera {
 interface Result { void frame(byte[] jpeg); void error(String reason); }
 private final CameraManager manager;
 private final Result callback;
 private HandlerThread thread;
 private Handler handler;
 private CameraDevice camera;
 private CameraCaptureSession session;
 private ImageReader reader;
 private int revision;
 private long last;
 private int rotation;

 VisionCamera(Context owner,Result callback){
  manager=owner.getSystemService(CameraManager.class);
  this.callback=callback;
 }

 @SuppressLint("MissingPermission")
 synchronized void start(int displayDegrees){
  stop();
  int request=revision;
  try{
   String chosen=null;
   for(String id:manager.getCameraIdList()){
    Integer lens=manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
    if(chosen==null)chosen=id;
    if(lens!=null&&lens==CameraCharacteristics.LENS_FACING_BACK){chosen=id;break;}
   }
   if(chosen==null){callback.error("No camera available");return;}
   CameraCharacteristics device=manager.getCameraCharacteristics(chosen);
   Integer sensor=device.get(CameraCharacteristics.SENSOR_ORIENTATION);
   Integer lens=device.get(CameraCharacteristics.LENS_FACING);
   int angle=sensor==null?0:sensor;
   rotation=(angle+(lens!=null&&lens==CameraCharacteristics.LENS_FACING_FRONT?displayDegrees:-displayDegrees)+360)%360;
   android.hardware.camera2.params.StreamConfigurationMap map=device.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
   android.util.Size[] sizes=map==null?null:map.getOutputSizes(ImageFormat.YUV_420_888);
   if(sizes==null||sizes.length==0){callback.error("Camera frame format unavailable");return;}
   android.util.Size size=sizes[0];
   for(android.util.Size candidate:sizes)
    if(Math.abs(area(candidate)-307200)<Math.abs(area(size)-307200))size=candidate;
   thread=new HandlerThread("Luma camera frames");
   thread.start();handler=new Handler(thread.getLooper());
   last=0;
   reader=ImageReader.newInstance(size.getWidth(),size.getHeight(),ImageFormat.YUV_420_888,2);
   reader.setOnImageAvailableListener(source->read(source,request),handler);
   manager.openCamera(chosen,new CameraDevice.StateCallback(){
    @Override public void onOpened(CameraDevice opened){configure(opened,request);}
    @Override public void onDisconnected(CameraDevice device){device.close();failed(request,"Camera disconnected");}
    @Override public void onError(CameraDevice device,int error){device.close();failed(request,"Camera could not open");}
   },handler);
  }catch(Exception e){failed(request,"Camera unavailable. Check Android camera permission.");}
 }
 private static int area(android.util.Size s){return s.getWidth()*s.getHeight();}
 private synchronized void configure(CameraDevice opened,int request){
  if(request!=revision){opened.close();return;}
  camera=opened;
  try{
   Surface surface=reader.getSurface();
   CaptureRequest.Builder capture=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
   capture.addTarget(surface);
   camera.createCaptureSession(Collections.singletonList(surface),new CameraCaptureSession.StateCallback(){
    @Override public void onConfigured(CameraCaptureSession active){
     synchronized(VisionCamera.this){
      if(request!=revision){active.close();return;}
      session=active;
      try{active.setRepeatingRequest(capture.build(),null,handler);}
      catch(CameraAccessException e){failed(request,"Camera preview unavailable");}
     }
    }
    @Override public void onConfigureFailed(CameraCaptureSession failed){failed(request,"Camera preview unavailable");}
   },handler);
  }catch(Exception e){failed(request,"Camera preview unavailable");}
 }
 private synchronized void failed(int request,String message){
  if(request!=revision)return;
  stop();callback.error(message);
 }
 private void read(ImageReader input,int request){
  try(Image image=input.acquireLatestImage()){
   long time=SystemClock.elapsedRealtime();
   if(image==null||time-last<450)return;
   last=time;
   byte[] jpeg=convert(image);
   int angle;
   synchronized(this){if(request!=revision)return;angle=rotation;}
   if(angle!=0){
    Bitmap original=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length);
    if(original==null)return;
    Matrix matrix=new Matrix();matrix.postRotate(angle);
    Bitmap turned=Bitmap.createBitmap(original,0,0,original.getWidth(),original.getHeight(),matrix,true);
    ByteArrayOutputStream out=new ByteArrayOutputStream();
    turned.compress(Bitmap.CompressFormat.JPEG,78,out);jpeg=out.toByteArray();
    if(turned!=original)turned.recycle();original.recycle();
   }
   synchronized(this){if(request==revision)callback.frame(jpeg);}
  }catch(RuntimeException ignored){}
 }
 private static byte[] convert(Image image){
  int w=image.getWidth(),h=image.getHeight();
  byte[] nv21=new byte[w*h*3/2];
  Image.Plane[] planes=image.getPlanes();
  for(int i=0;i<3;i++){
   int columns=i==0?w:w/2,rows=i==0?h:h/2;
   Image.Plane plane=planes[i];
   ByteBuffer src=plane.getBuffer();
   int stride=plane.getRowStride(),step=plane.getPixelStride();
   for(int y=0;y<rows;y++)for(int x=0;x<columns;x++){
    int dest=i==0?y*w+x:w*h+y*w+2*x+(i==1?1:0);
    nv21[dest]=src.get(y*stride+x*step);
   }
  }
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  new YuvImage(nv21,ImageFormat.NV21,w,h,null).compressToJpeg(new Rect(0,0,w,h),78,out);
  return out.toByteArray();
 }
 synchronized void stop(){
  revision++;
  if(session!=null)session.close();session=null;
  if(camera!=null)camera.close();camera=null;
  if(reader!=null){
   ImageReader closing=reader;reader=null;
   if(handler!=null)handler.post(closing::close);else closing.close();
  }
  if(thread!=null)thread.quitSafely();
  thread=null;handler=null;
 }
}
