package app.a17.assistant;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

public final class FloatKeeper extends Service {
 private static final String CHANNEL="luma_background";
 private static final String CLOSE="app.luma.buddy.zen.CLOSE_FLOATER";

 @Override public IBinder onBind(Intent intent){return null;}

 @Override public int onStartCommand(Intent intent,int flags,int startId){
  // Satisfy Android's foreground-start contract even if Luma just returned to the foreground.
  NotificationManager notifications=getSystemService(NotificationManager.class);
  notifications.createNotificationChannel(new NotificationChannel(CHANNEL,"Luma floater",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(this,92,new Intent(this,MainActivity.class)
   .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),PendingIntent.FLAG_IMMUTABLE);
  PendingIntent close=PendingIntent.getService(this,93,new Intent(this,FloatKeeper.class)
   .setAction(CLOSE),PendingIntent.FLAG_IMMUTABLE);
  Notification notification=new Notification.Builder(this,CHANNEL)
   .setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle("Luma floater")
   .setContentText("Local chat is available in the background").setContentIntent(open)
   .setOngoing(true).setOnlyAlertOnce(true)
   .addAction(new Notification.Action.Builder(null,"Close floater",close).build()).build();
  try{
   if(Build.VERSION.SDK_INT>=34)startForeground(752,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
   else startForeground(752,notification);
  }catch(RuntimeException denied){
   stopSelf(startId);
   return START_NOT_STICKY;
  }
  if(intent!=null&&CLOSE.equals(intent.getAction())){
   if(FloatWindow.showing())FloatWindow.hide();
   else FloatHandoff.close(this);
  }
  if(!FloatHandoff.wantsService())stopSelf(startId);
  return START_NOT_STICKY;
 }

 @Override public void onTaskRemoved(Intent rootIntent){
  if(FloatWindow.showing())FloatWindow.hide();
  else FloatHandoff.close(this);
  super.onTaskRemoved(rootIntent);
 }
}
