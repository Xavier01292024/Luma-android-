package app.a17.assistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class VoicePage extends Activity {
 private static final int MIC=89,WAKE_MIC=90,WAKE_NOTICES=91;
 private OfflineDictation dictation;
 private TextView status,result,availability;
 private Button test,wake;
 private TextView wakeStatus;

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  LinearLayout page=NativeUi.page(this,"Voice",this::finish);
  LinearLayout device=NativeUi.card(page,"On-device speech");
  availability=NativeUi.note(device,"");
  NativeUi.note(device,"Dictation and Show & Tell use the phone microphone and Android’s local speech engine.");
  NativeUi.button(device,"Android speech settings",()->{
   try{startActivity(new Intent("android.settings.VOICE_INPUT_SETTINGS"));}
   catch(RuntimeException unavailable){Chats.toast(this,"Open Android Settings and search for speech recognition");}
  });
  LinearLayout wakeCard=NativeUi.card(page,"Hey Luma");
  NativeUi.note(wakeCard,"Start offline wake listening, then minimize Luma. Say “Hey Luma” followed by your question. Tap the notification to open Luma. Use Stop wake listening to end the session.");
  wake=NativeUi.button(wakeCard,"Start wake listening",this::toggleWake);
  wakeStatus=NativeUi.note(wakeCard,"");
  LinearLayout check=NativeUi.card(page,"Microphone check");
  test=NativeUi.button(check,"Test microphone",this::start);
  status=NativeUi.note(check,"");
  status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
  result=NativeUi.note(check,"");
  result.setTextIsSelectable(true);
  dictation=new OfflineDictation(this,new OfflineDictation.Listener(){
   public void onWords(String words){result.setText(words);}
   public void onStatus(String message,boolean running){
    status.setText(message);test.setText(running?"Cancel microphone":"Test microphone");
   }
  });
 }

 private void toggleWake(){
  if(WakeListener.armed()){
   stopService(new Intent(this,WakeListener.class));
   wake.setText("Start wake listening");
   wakeStatus.setText("Wake listening stopped.");
   return;
  }
  if(!OfflineDictation.available(this)){wakeStatus.setText("Install or enable Android’s on-device speech engine first.");return;}
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},WAKE_MIC);return;
  }
  if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},WAKE_NOTICES);return;
  }
  android.app.NotificationManager notices=getSystemService(android.app.NotificationManager.class);
  if(!notices.areNotificationsEnabled()){
   wakeStatus.setText("Enable Luma notifications to receive a wake alert.");
   return;
  }
  if(dictation.listening()){dictation.stop();test.setText("Test microphone");}
  try{
   startForegroundService(new Intent(this,WakeListener.class));
   wake.setText("Stop wake listening");
   wakeStatus.setText("Leave this screen and minimize Luma to begin listening.");
  }catch(RuntimeException unavailable){wakeStatus.setText("Android did not allow wake listening to start.");}
 }

 private void start(){
  if(dictation.listening()){
   dictation.stop();status.setText("Microphone stopped");test.setText("Test microphone");return;
  }
  result.setText("");
  if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC);return;
  }
  dictation.start();
 }

 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==WAKE_MIC||request==WAKE_NOTICES){
   if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)toggleWake();
   else wakeStatus.setText("Wake listening needs microphone access and notifications.");
   return;
  }
  if(request!=MIC)return;
  if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)dictation.start();
  else status.setText("Microphone permission was not granted.");
 }

 @Override protected void onResume(){
  super.onResume();
  wake.setText(WakeListener.armed()?"Stop wake listening":"Start wake listening");
  availability.setText(OfflineDictation.available(this)?"Local speech engine available":"No local speech engine reported by Android");
 }
 @Override protected void onPause(){
  if(dictation.listening()){dictation.stop();status.setText("Microphone stopped");test.setText("Test microphone");}
  super.onPause();
 }
}
