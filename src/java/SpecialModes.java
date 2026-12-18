package app.a17.assistant;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

public final class SpecialModes extends Activity {
 static void open(Context context){
  if(context instanceof MainActivity)DeviceTools.setHost(context);
  Intent intent=new Intent(context,SpecialModes.class);
  if(!(context instanceof Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  try{context.startActivity(intent);}
  catch(RuntimeException unavailable){Chats.toast(context,"Could not open Luma modes");}
 }

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout page=NativeUi.page(this,"Modes",this::finish);
  item(page,"Emulator","Watch and control a paired Android emulator.",()->SettingsHome.openEmulator(this));
  item(page,"Live View","Preview a camera, photo, Android app, or screen.",()->Chats.vision(this));
  item(page,"Device tools","View connected devices and run approved diagnostics.",()->SettingsHome.openDeviceTools(this));
  item(page,"Browser","Open a web page or an offline HTML file.",()->LumaBrowser.open(this,null));
  item(page,"Research & fixes","Ask for an offline troubleshooting plan or search public sources.",()->IssueResearch.open(this,""));
  item(page,"Termux","Open the installed terminal and hand off text you choose.",()->TermuxPage.open(this,""));
  item(page,"USB / OTG","Detect the connected phone and read supported Fastboot status.",()->OtgPage.open(this));
  item(page,"Qualcomm USB diagnostics","Identify Qualcomm devices and supported USB interfaces.",()->OtgPage.openQualcomm(this));
  NativeUi.button(page,"Help & FAQs",()->LumaHelp.open(this));
 }

 private void item(LinearLayout page,String title,String description,Runnable open){
  LinearLayout card=NativeUi.card(page,"");
  NativeUi.button(card,title,open);
  NativeUi.note(card,description);
 }
}
