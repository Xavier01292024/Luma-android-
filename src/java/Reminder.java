package app.a17.assistant;

import android.app.*;
import android.content.*;
import android.util.Log;
import org.json.*;

public class Reminder extends BroadcastReceiver {
 private static final String STORE="reminders";

 static void saveAndSchedule(Context context,String id,JSONObject entry)throws JSONException {
  SharedPreferences store=context.getSharedPreferences(STORE,Context.MODE_PRIVATE);
  store.edit().putString(id,entry.toString()).apply();
  try {
   schedule(context,id,entry.getLong("time"));
  } catch(RuntimeException | JSONException failure) {
   store.edit().remove(id).apply();
   throw failure;
  }
 }

 private static void schedule(Context context,String id,long when) {
  AlarmManager alarms=context.getSystemService(AlarmManager.class);
  alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,Chats.alarm(context,id));
 }

 @Override public void onReceive(Context context,Intent intent) {
  String action=intent.getAction();
  if(action==null)return;
  if("USB_ACCESS".equals(action)){
   Chats.toast(context,"Refresh USB & OTG to check permission");
   return;
  }
  SharedPreferences store=context.getSharedPreferences(STORE,Context.MODE_PRIVATE);
  if(Intent.ACTION_BOOT_COMPLETED.equals(action)){
   restoreUpcoming(context,store);
   return;
  }
  String saved=store.getString(action,null);
  if(saved==null)return;
  try {
   JSONObject item=new JSONObject(saved);
   boolean posted=notifyReminder(context,action,item);
   if(posted)store.edit().remove(action).apply();
  } catch(JSONException failure) {
   Log.w("LumaReminder","Invalid reminder entry",failure);
   store.edit().remove(action).apply();
  }
 }

 private static void restoreUpcoming(Context context,SharedPreferences store) {
  long now=System.currentTimeMillis();
  for(java.util.Map.Entry<String,?> entry:store.getAll().entrySet()){
   if(!(entry.getValue() instanceof String))continue;
   try {
    long when=new JSONObject((String)entry.getValue()).getLong("time");
    if(when>now)schedule(context,entry.getKey(),when);
   } catch(JSONException | RuntimeException failure) {
    Log.w("LumaReminder","Could not restore a scheduled reminder",failure);
   }
  }
 }

 private static boolean notifyReminder(Context context,String id,JSONObject item)throws JSONException {
  NotificationManager notifications=context.getSystemService(NotificationManager.class);
  if(!notifications.areNotificationsEnabled())return false;
  NotificationChannel channel=notifications.getNotificationChannel(Chats.REPLIES);
  if(channel==null||channel.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
  String text=item.getString("body");
  PendingIntent open=PendingIntent.getActivity(context,0,
   new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP),
   PendingIntent.FLAG_IMMUTABLE);
  Notification notification=new Notification.Builder(context,Chats.REPLIES)
   .setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(item.getString("chat"))
   .setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text))
   .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build();
  try {
   notifications.notify(id,1,notification);
   return true;
  } catch(SecurityException denied) {
   return false;
  }
 }
}
