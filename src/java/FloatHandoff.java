package app.a17.assistant;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import java.lang.ref.WeakReference;

final class FloatHandoff {
 private static final String ENABLED="auto_handoff";
 private static final Handler UI=new Handler(Looper.getMainLooper());
 private static WeakReference<MainActivity> chat=new WeakReference<>(null);
 private static Activity visibleActivity;
 private static Application application;
 private static boolean leaving,background;
 private static int transition;

 static MainActivity chat(){
  MainActivity main=chat.get();
  return main==null||main.isDestroyed()||main.isFinishing()||main.live==null?null:main;
 }

 static boolean enabled(Context context){
  return context.getSharedPreferences("luma_orb",0).getBoolean(ENABLED,true);
 }

 static void setEnabled(MainActivity main,boolean value){
  main.getSharedPreferences("luma_orb",0).edit().putBoolean(ENABLED,value).apply();
  if(!value){transition++;leaving=false;background=false;FloatWindow.rest();stopService(main);}
 }

 static void resumed(MainActivity main){
  if(main.shared)return;
  chat=new WeakReference<>(main);
  visibleActivity=main;
  register(main.getApplication());
  enterApp(main);
 }

 private static void register(Application app){
  if(application!=null)return;
  application=app;
  app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
   @Override public void onActivityResumed(Activity activity){
    visibleActivity=activity;
    enterApp(activity);
   }
   @Override public void onActivityPaused(Activity activity){
    if(visibleActivity==activity)visibleActivity=null;
   }
   @Override public void onActivityStopped(Activity activity){
    MainActivity main=chat();
    if(main==null||visibleActivity!=null||background||!enabled(main))return;
    // Android can move the task to the background without onUserLeaveHint.
    leaving=true;
    int ticket=++transition;
    UI.postDelayed(()->{
     if(ticket!=transition||visibleActivity!=null||!leaving||chat()!=main)return;
     if(!enabled(main)||!Settings.canDrawOverlays(main)){
      leaving=false;
      stopService(main);
      return;
     }
     background=FloatWindow.show(main);
     if(background){
      FloatWindow.current.handoff=true;
      FloatWindow.syncChat();
      UI.postDelayed(()->{if(ticket==transition&&ownsComposer())startService(main);},150);
     }else{leaving=false;stopService(main);}
    },250);
   }
   @Override public void onActivityDestroyed(Activity activity){
    if(visibleActivity==activity)visibleActivity=null;
    if(chat.get()==activity){
     chat.clear();
     leaving=false;
     background=false;
     transition++;
     FloatWindow.rest();
     stopService(activity);
    }
   }
   @Override public void onActivityCreated(Activity activity,Bundle state){}
   @Override public void onActivityStarted(Activity activity){}
   @Override public void onActivitySaveInstanceState(Activity activity,Bundle state){}
  });
 }

 private static void enterApp(Context context){
  leaving=false;
  background=false;
  transition++;
  FloatWindow.rest();
  stopService(context);
 }

 static void leaving(MainActivity main){
  if(main!=chat()||!enabled(main)||!Settings.canDrawOverlays(main))return;
  leaving=true;
 }

 static boolean minimize(MainActivity main){
  if(main!=chat()||!enabled(main)||!Settings.canDrawOverlays(main))return false;
  leaving(main);
  if(main.moveTaskToBack(true))return true;
  enterApp(main);
  return false;
 }

 static boolean ownsComposer(){
  return background&&visibleActivity==null&&chat()!=null;
 }

 static void close(Context context){
  leaving=false;
  transition++;
  MainActivity main=chat();
  if(background&&main!=null)Chats.halt(main,true);
  background=false;
  stopService(context);
 }

 static boolean wantsService(){return leaving||background;}

 private static void startService(Context context){
  try{context.startForegroundService(new Intent(context,FloatKeeper.class));}
  catch(RuntimeException unavailable){
   android.util.Log.w("LumaHandoff","Android deferred the floater service",unavailable);
  }
 }

 private static void stopService(Context context){
  context.stopService(new Intent(context,FloatKeeper.class));
 }
}
