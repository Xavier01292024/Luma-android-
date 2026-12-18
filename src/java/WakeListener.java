package app.a17.assistant;

import android.app.Activity;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WakeListener extends Service implements Application.ActivityLifecycleCallbacks {
 static final String STOP="app.luma.buddy.zen.STOP_WAKE";
 private static final String CHANNEL="luma_wake";
 private static final int NOTICE=770;
 private static final Pattern PHRASE=Pattern.compile("^\\s*hey[\\s,]+luma\\b[\\s,.:!?-]*(.*)$",
  Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
 private static boolean armed;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final Set<Activity> visible=Collections.newSetFromMap(new IdentityHashMap<>());
 private OfflineDictation mic;
 private boolean originVisible=true,ending;
 private int errors;
 private final Runnable listen=()->{
  if(!ending&&!originVisible&&visible.isEmpty()&&!mic.listening())mic.start();
 };

 static boolean armed(){return armed;}

 @Override public IBinder onBind(Intent intent){return null;}

 @Override public void onCreate(){
  super.onCreate();
  getApplication().registerActivityLifecycleCallbacks(this);
  mic=new OfflineDictation(this,new OfflineDictation.Listener(){
   public void onWords(String words){
    errors=0;
    Matcher found=PHRASE.matcher(words);
    if(found.matches()){
     String text=found.group(1).trim();
     if(text.length()>400)text=text.substring(0,400);
     getSystemService(NotificationManager.class).notify(NOTICE+1,
      notification(text.isEmpty()?"Hey Luma heard":"Hey Luma · draft ready",text,false));
     schedule(1200);
    }else schedule(700);
   }
   public void onStatus(String message,boolean active){
    if(active){
     if("Listening offline…".equals(message))getSystemService(NotificationManager.class).notify(NOTICE,notification("Hey Luma armed",null,true));
     return;
    }
    if(ending||originVisible||!visible.isEmpty()||"Transcribed offline".equals(message))return;
    if(message.startsWith("No speech")){errors=0;schedule(1000);return;}
    errors=Math.min(errors+1,15);
    getSystemService(NotificationManager.class).notify(NOTICE,
     notification("Hey Luma · retrying microphone",null,true));
    schedule(Math.min(30000L,2000L*errors));
   }
  });
 }

 @Override public int onStartCommand(Intent intent,int flags,int startId){
  if(intent!=null&&STOP.equals(intent.getAction())){
   ending=true;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY;
  }
  try{
   startForeground(NOTICE,notification("Hey Luma armed",null,true),ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
  }catch(RuntimeException denied){ending=true;stopSelf();return START_NOT_STICKY;}
  armed=true;
  ui.removeCallbacksAndMessages(null);
  if(!originVisible&&visible.isEmpty())schedule(500);
  return START_NOT_STICKY;
 }

 private Notification notification(String title,String text,boolean ongoing){
  getSystemService(NotificationManager.class).createNotificationChannel(
   new NotificationChannel(CHANNEL,"Hey Luma",NotificationManager.IMPORTANCE_LOW));
  Intent open=new Intent(this,WakeEntry.class);
  if(text!=null)open.putExtra("draft",text);
  PendingIntent launch=PendingIntent.getActivity(this,text==null?771:772,open,
   PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Notification.Builder builder=new Notification.Builder(this,CHANNEL)
   .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle(title)
   .setContentText(ongoing?"Listening offline when the app is in the background":"Tap to open Luma")
   .setContentIntent(launch).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(ongoing)
   .setAutoCancel(!ongoing).setOnlyAlertOnce(ongoing);
  if(ongoing){
   PendingIntent stop=PendingIntent.getService(this,773,new Intent(this,WakeListener.class).setAction(STOP),
    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
   builder.addAction(new Notification.Action.Builder(null,"Stop listening",stop).build());
  }
  return builder.build();
 }

 private void schedule(long delay){
  ui.removeCallbacks(listen);
  ui.postDelayed(listen,delay);
 }

 @Override public void onActivityResumed(Activity activity){
  originVisible=false;
  visible.add(activity);
  ui.removeCallbacks(listen);
  if(mic.listening())mic.stop();
 }
 @Override public void onActivityPaused(Activity activity){
  originVisible=false;
  visible.remove(activity);
  if(visible.isEmpty())schedule(700);
 }
 @Override public void onActivityCreated(Activity activity,Bundle state){}
 @Override public void onActivityStarted(Activity activity){}
 @Override public void onActivityStopped(Activity activity){}
 @Override public void onActivitySaveInstanceState(Activity activity,Bundle state){}
 @Override public void onActivityDestroyed(Activity activity){visible.remove(activity);}

 @Override public void onDestroy(){
  ending=true;armed=false;
  ui.removeCallbacksAndMessages(null);
  getApplication().unregisterActivityLifecycleCallbacks(this);
  mic.stop();
  super.onDestroy();
 }
}
