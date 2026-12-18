package app.a17.assistant;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

final class SettingsHome {
 private final MainActivity activity;
 private final Dialog dialog;
 private final LinearLayout root,content;
 private final ScrollView scroll;
 private final TextView title;
 private final Button basicTab,advancedTab;
 private final LinkedHashMap<String,List<View>> groups=new LinkedHashMap<>();
 private final ArrayList<View> original=new ArrayList<>();
 private String page="";
 private String controlsParent="";
 private boolean advancedSelected;

 static void open(MainActivity a,LinearLayout panel){
  if(a.isFinishing()||a.live.settingsPage!=null)return;
  a.live.settingsPage=new SettingsHome(a,panel);
  a.live.settingsPage.show();
 }
 private SettingsHome(MainActivity a,LinearLayout panel){
  activity=a;
  dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar){
   @Override public void onBackPressed(){back();}
  };
  root=NativeUi.column(a);
  LinearLayout bar=NativeUi.row(root);
  bar.setGravity(Gravity.CENTER_VERTICAL);
  bar.addView(Chats.button(a,"‹ Back",v->back()));
  title=new TextView(a);
  title.setPadding(Chats.dp(title,14),0,0,0);
  title.setTextSize(24);title.setTextColor(-1);
  bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  bar.addView(Chats.button(a,"Search",v->search()));
  LinearLayout tabs=NativeUi.row(root);
  basicTab=NativeUi.button(tabs,"General",()->home());
  advancedTab=NativeUi.button(tabs,"Advanced",()->advanced());
  scroll=new ScrollView(a);
  content=NativeUi.column(a);
  scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
  root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  String category="General";
  for(int i=0;i<panel.getChildCount();i++){
   View view=panel.getChildAt(i);
   original.add(view);
   if("settings-category".equals(view.getTag())&&view instanceof TextView)category=((TextView)view).getText().toString();
   else groups.computeIfAbsent(category,k->new ArrayList<>()).add(view);
  }
  dialog.setContentView(root);
  Chats.borders(dialog.getWindow(),root,13);
  dialog.setOnDismissListener(d->{
   panel.removeAllViews();
   for(View view:original){Chats.detach(view);panel.addView(view);}
   a.live.settingsPage=null;
  });
 }
 private void show(){
  home();
  dialog.show();
  dialog.getWindow().setLayout(-1,-1);
 }
 static boolean matchesSearch(String query,String keywords){
  String searchable=keywords.toLowerCase(Locale.ROOT);
  for(String term:query.trim().toLowerCase(Locale.ROOT).split("\\s+"))
   if(!searchable.contains(term))return false;
  return true;
 }
 private void search(){
  EditText field=new EditText(activity);
  field.setSingleLine(true);
  field.setHint("Search settings and help");
  LinearLayout body=NativeUi.column(activity);
  body.addView(field);
  ScrollView list=new ScrollView(activity);
  LinearLayout results=NativeUi.column(activity);
  list.addView(results);
  body.addView(list,new LinearLayout.LayoutParams(-1,NativeUi.dp(body,280)));
  android.app.AlertDialog search=new android.app.AlertDialog.Builder(activity)
   .setTitle("Search Luma").setView(body).setNegativeButton("Close",null).create();
  Map<String,Runnable> links=new LinkedHashMap<>();
  for(String group:groups.keySet())links.put(group,()->group(group));
  links.put("Screen & app controls · accessibility",this::controls);
  links.put("App permissions · storage camera microphone",this::permissions);
  links.put("Local coding · Java compile workspace",this::localCoding);
  links.put("Mode instructions · workflows",this::instructions);
  links.put("Keyboard & Gboard · typing",this::keyboard);
  links.put("Floater handoff · background",this::floater);
  links.put("Live vision · screen share coach",()->Chats.vision(activity));
  links.put("Termux · USB ADB Fastboot Moto sideload packages",()->TermuxPage.open(activity,""));
  links.put("Emulator console",()->openEmulator(activity));
  links.put("GitHub plugins",this::plugins);
  links.put("Help & FAQs · how to use Luma",()->LumaHelp.open(activity));
  Runnable update=()->{
   results.removeAllViews();
   for(Map.Entry<String,Runnable> item:links.entrySet()){
    if(matchesSearch(field.getText().toString(),item.getKey()))
     NativeUi.button(results,item.getKey(),()->{search.dismiss();item.getValue().run();});
   }
   if(results.getChildCount()==0)NativeUi.note(results,"No matching settings.");
  };
  field.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence text,int start,int count,int after){}
   public void onTextChanged(CharSequence text,int start,int before,int count){update.run();}
   public void afterTextChanged(android.text.Editable text){}
  });
  update.run();
  search.show();
 }
 private void screen(String name){
  page=name;
  title.setText(name.isEmpty()?"Settings":name);
  for(List<View> views:groups.values())for(View view:views)Chats.detach(view);
  content.removeAllViews();
  scroll.scrollTo(0,0);
 }
 private void back(){
  if(page.isEmpty())dialog.dismiss();
  else if(page.equals("Advanced"))home();
  else if(page.equals("Screen & app controls")){
   if(controlsParent.equals("App permissions & access"))permissions();
   else if(controlsParent.equals("Developer options"))developer();
   else advanced();
  }
  else if(advancedSelected)advanced();
  else home();
 }
 private void home(){
  advancedSelected=false;
  screen("");
  updateTabs();
  LinearLayout main=NativeUi.card(content,"Assistant settings");
  Switch auto=new Switch(activity);
  auto.setText("Choose model for each task");
  auto.setTextColor(-1);
  auto.setChecked(activity.getPreferences(0).getBoolean("auto_model",true));
  auto.setOnCheckedChangeListener((view,checked)->activity.getPreferences(0).edit().putBoolean("auto_model",checked).apply());
  Chats.setting(main,auto);
  Switch progress=new Switch(activity);
  progress.setText("Show progress summaries");
  progress.setTextColor(-1);
  progress.setChecked(activity.getPreferences(0).getBoolean("progress_summary",true));
  progress.setOnCheckedChangeListener((view,checked)->activity.getPreferences(0).edit().putBoolean("progress_summary",checked).apply());
  Chats.setting(main,progress);
  NativeUi.note(main,"Uses the downloaded coding model for coding requests and the fast model for other chat. If the preferred model is missing, the current model remains active.");
  NativeUi.button(main,"Mode instructions",this::instructions);
  NativeUi.button(main,"Local coding",this::localCoding);
  for(String group:groups.keySet()){
   if(!group.equals("Device shortcuts")&&!group.equals("Files & special access")&&!group.equals("Chat data"))NativeUi.button(main,group,()->group(group));
  }
  LinearLayout personal=NativeUi.card(content,"Input & accessibility");
  NativeUi.button(personal,"Keyboard & Gboard",this::keyboard);
  NativeUi.button(personal,"Floater handoff",this::floater);
  NativeUi.button(personal,"Help & FAQs",()->LumaHelp.open(activity));
 }
 private void updateTabs(){
  Chats.style(basicTab,!advancedSelected);
  Chats.style(advancedTab,advancedSelected);
  basicTab.setTextColor(advancedSelected?0xffcdf5ff:0xff102720);
  advancedTab.setTextColor(advancedSelected?0xff102720:0xffcdf5ff);
  basicTab.setSelected(!advancedSelected);
  advancedTab.setSelected(advancedSelected);
 }
 private void advanced(){
  advancedSelected=true;
  screen("Advanced");
  updateTabs();
  LinearLayout access=NativeUi.card(content,"Access & storage");
  NativeUi.button(access,"App permissions & access",this::permissions);
  if(groups.containsKey("Files & special access"))NativeUi.button(access,"Files & special access",()->group("Files & special access"));
  if(groups.containsKey("Chat data"))NativeUi.button(access,"Chat data",()->group("Chat data"));
  LinearLayout tools=NativeUi.card(content,"Developer tools");
  NativeUi.button(tools,"Developer options",this::developer);
  NativeUi.button(tools,"Screen & app controls",this::controls);
  NativeUi.button(tools,"Termux",()->TermuxPage.open(activity,""));
  NativeUi.button(tools,"Modes",()->SpecialModes.open(activity));
  NativeUi.button(tools,"Plugins",this::plugins);
 }
 private void permissions(){
  screen("App permissions & access");
  LinearLayout card=NativeUi.card(content,"Android permissions");
  NativeUi.note(card,"Review Luma's camera, microphone and notification permissions in Android settings.");
  NativeUi.button(card,"Open Luma permissions",()->launch(activity,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+activity.getPackageName()))));
  NativeUi.note(card,"Allow all-files access to use supported shared-storage tools.");
  NativeUi.button(card,"All-files access",()->launch(activity,new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+activity.getPackageName()))));
  NativeUi.button(card,"Display over other apps",this::overlayPermission);
  NativeUi.button(card,"Notification settings",()->launch(activity,new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,activity.getPackageName())));
  NativeUi.button(card,"Background battery settings",()->launch(activity,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+activity.getPackageName()))));
  NativeUi.note(card,"Screen capture is approved when you start sharing. USB access is approved when a connected device is selected. Termux command access is configured in Termux.");
  NativeUi.button(card,"Connect to Termux",()->TermuxPage.showConnectionSetup(activity));
  NativeUi.button(card,"Screen and app controls",this::controls);
 }
 private void localCoding(){
  screen("Local coding");
  LinearLayout card=NativeUi.card(content,"Code on this phone");
  NativeUi.note(card,"Choose a downloaded coding model, work on files in Luma, and run supported code on this phone.");
  NativeUi.button(card,"Choose coding model",()->{
   dialog.dismiss();
   activity.modelButton.performClick();
  });
  NativeUi.button(card,"Open coding workspace",()->{
   dialog.dismiss();
   Chats.ide(activity,null);
  });
  NativeUi.button(card,"Open Termux tools",()->TermuxPage.open(activity,""));
  NativeUi.button(card,"Connect to Termux",()->TermuxPage.showConnectionSetup(activity));
  NativeUi.note(card,"Auto coding can update the open Java file and compile the project. Review the result and run it in a suitable environment.");
 }
 private void instructions(){
  screen("Mode instructions");
  LinearLayout card=NativeUi.card(content,"Instructions for Luma");
  NativeUi.note(card,"These instructions are added to chat and coding requests. Describe your workflow, preferred tools, or how you want progress reported.");
  EditText text=new EditText(activity);
  text.setTextColor(-1);text.setHintTextColor(0xffaab7b2);
  text.setHint("Example: Explain the next coding step and show progress.");
  text.setMinLines(4);text.setMaxLines(10);
  text.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(800)});
  text.setText(activity.getPreferences(0).getString("workflow_instruction",""));
  card.addView(text,new LinearLayout.LayoutParams(-1,-2));
  NativeUi.button(card,"Save instructions",()->{
   activity.getPreferences(0).edit().putString("workflow_instruction",text.getText().toString().trim()).apply();
   Chats.toast(activity,"Instructions saved");
  });
 }
 private void keyboard(){
  screen("Keyboard & Gboard");
  LinearLayout card=NativeUi.card(content,"Keyboard");
  String current=Settings.Secure.getString(activity.getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
  if(current!=null&&current.startsWith("com.google.android.inputmethod.latin/")){
   NativeUi.note(card,"Gboard is selected.");
  }else{
   NativeUi.note(card,"Select Gboard in Android’s keyboard picker when it is installed and enabled.");
  }
  NativeUi.button(card,"Switch keyboard",()->{
   android.view.inputmethod.InputMethodManager keyboards=activity.getSystemService(android.view.inputmethod.InputMethodManager.class);
   if(keyboards!=null)keyboards.showInputMethodPicker();
  });
  NativeUi.button(card,"Manage keyboards",()->launch(activity,new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
  NativeUi.button(card,"Return to chat",()->{
   dialog.dismiss();
   if(activity.live.pages!=null)activity.live.pages.select(true);
   activity.input.requestFocus();
   activity.input.post(()->{
    android.view.inputmethod.InputMethodManager keyboards=activity.getSystemService(android.view.inputmethod.InputMethodManager.class);
    if(keyboards!=null)keyboards.showSoftInput(activity.input,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
   });
  });
  NativeUi.note(card,"Select text in another app and choose Luma in its selection or Share menu to bring it into Luma.");
 }
 private void group(String name){
  screen(name);
  LinearLayout card=NativeUi.card(content,"");
  for(View view:groups.get(name))Chats.setting(card,view);
  Chats.refreshPanel(activity);
 }
 private void floater(){
  screen("Floater handoff");
  LinearLayout card=NativeUi.card(content,"One conversation");
  NativeUi.note(card,"When Luma leaves the foreground, its floater can continue the same chat. Returning to the app rests the floater.");
  NativeUi.note(card,"A running reply shows its current stage in the floater. Android may stop work if the app is closed or memory is low.");
  NativeUi.button(card,"Battery settings",()->launch(activity,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+activity.getPackageName()))));
  Switch automatic=new Switch(activity);
  automatic.setText("Open the floater when Luma minimizes");
  automatic.setTextColor(-1);
  automatic.setChecked(FloatHandoff.enabled(activity));
  automatic.setOnCheckedChangeListener((view,checked)->{
   FloatHandoff.setEnabled(activity,checked);
   if(checked&&!Settings.canDrawOverlays(activity))overlayPermission();
  });
  LumaHelp.attach(automatic);
  Chats.setting(card,automatic);
  if(!Settings.canDrawOverlays(activity)){
   NativeUi.note(card,"Android needs permission to display Luma over other apps.");
   NativeUi.button(card,"Allow display over other apps",this::overlayPermission);
  }
  NativeUi.button(card,"Minimize to floater",()->{
   if(!Settings.canDrawOverlays(activity)){overlayPermission();return;}
   FloatHandoff.setEnabled(activity,true);
   dialog.dismiss();
   FloatHandoff.minimize(activity);
  });
 }
 private void overlayPermission(){
  launch(activity,new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+activity.getPackageName())));
 }
 private void developer(){
  screen("Developer options");
  LinearLayout card=NativeUi.card(content,"Device tools");
  NativeUi.button(card,"Screen & app controls",this::controls);
  NativeUi.button(card,"Emulator",()->openEmulator(activity));
  NativeUi.button(card,"ADB, Fastboot & Snapdragon",this::deviceTools);
  NativeUi.button(card,"USB & OTG",()->Chats.usb(activity));
  List<View> shortcuts=groups.get("Device shortcuts");
  if(shortcuts!=null){
   LinearLayout extra=NativeUi.card(content,"Android shortcuts");
   for(View view:shortcuts)Chats.setting(extra,view);
  }
 }
 private void controls(){
  controlsParent=page;
  screen("Screen & app controls");
  LinearLayout local=NativeUi.card(content,"On-phone controls");
  SharedPreferences preferences=ScreenControls.preferences(activity);
  NativeUi.note(local,"Enable Luma in Android Accessibility and select allowed apps. In an allowed app, open Luma controls and choose an action. A pulse shows where it happens.");
  Switch enabled=new Switch(activity);
  enabled.setText("Enable floating app controls");
  enabled.setTextColor(-1);
  enabled.setChecked(preferences.getBoolean(ScreenControls.ENABLED,true));
  enabled.setOnCheckedChangeListener((view,checked)->preferences.edit().putBoolean(ScreenControls.ENABLED,checked).apply());
  Chats.setting(local,enabled);
  NativeUi.button(local,"Open Android Accessibility",()->launch(activity,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
  NativeUi.button(local,"Allowed apps",()->chooseControlledApps(preferences));
  LinearLayout capture=NativeUi.card(content,"View a screen");
  NativeUi.note(capture,"Android asks which app or screen to share. Vision and coach can describe the view.");
  NativeUi.button(capture,"Open Live vision",()->Chats.vision(activity));
  NativeUi.button(capture,"Display over other apps",()->launch(activity,new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+activity.getPackageName()))));
  LinearLayout app=NativeUi.card(content,"Select an app");
  NativeUi.note(app,"Choose an installed app to open. For taps and navigation on a paired emulator, open its console.");
  NativeUi.button(app,"Open installed app",()->chooseApp(activity));
  NativeUi.button(app,"Android app settings",()->launch(activity,new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)));
  NativeUi.button(app,"Paired emulator controls",()->openEmulator(activity));
 }
 private void chooseControlledApps(SharedPreferences preferences){
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  PackageManager packages=activity.getPackageManager();
  List<ResolveInfo> choices=new ArrayList<>(packages.queryIntentActivities(launcher,0));
  choices.sort(new ResolveInfo.DisplayNameComparator(packages));
  Map<String,String> apps=new LinkedHashMap<>();
  for(ResolveInfo choice:choices){
   String name=choice.activityInfo.packageName;
   if(ScreenControls.allowed(true,true,name,activity.getPackageName(),false))
    apps.putIfAbsent(name,choice.loadLabel(packages).toString());
  }
  String[] names=apps.keySet().toArray(new String[0]);
  String[] labels=apps.values().toArray(new String[0]);
  boolean[] checked=new boolean[names.length];
  for(int i=0;i<names.length;i++)checked[i]=preferences.getBoolean("app:"+names[i],false);
  new android.app.AlertDialog.Builder(activity).setTitle("Allowed apps")
   .setMultiChoiceItems(labels,checked,(entry,index,allowed)->{
    preferences.edit().putBoolean("app:"+names[index],allowed).apply();
   }).setPositiveButton("Done",null).show();
 }
 private void plugins(){
  screen("Plugins");
  LinearLayout cards=NativeUi.card(content,"Sign in when needed");
  NativeUi.note(cards,"Opening a plugin starts its official sign-in page. Luma does not sign in in the background.");
  NativeUi.button(cards,"GitHub · Sign in",()->signIn(activity,"https://github.com/login"));
 }
 static void signIn(Context context,String url){LumaBrowser.signIn(context,url);}
 static void openEmulator(Context context){launch(context,new Intent(context,EmulatorPanel.class));}
 private void deviceTools(){dialog.dismiss();openDeviceTools(activity);}
 static void openDeviceTools(Context context){DeviceTools.setHost(context);launch(context,new Intent(context,DeviceTools.class));}
 private static void launch(Context context,Intent intent){
  try{
   if(!(context instanceof android.app.Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   context.startActivity(intent);
  }catch(RuntimeException e){Chats.toast(context,"This screen is unavailable on the device");}
 }
 private static void chooseApp(MainActivity a){
  Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  PackageManager packages=a.getPackageManager();
  List<ResolveInfo> choices=new ArrayList<>(packages.queryIntentActivities(launcher,0));
  choices.sort(new ResolveInfo.DisplayNameComparator(packages));
  if(choices.isEmpty()){Chats.toast(a,"No launchable apps are visible");return;}
  String[] labels=new String[choices.size()];
  for(int i=0;i<labels.length;i++)labels[i]=choices.get(i).loadLabel(packages).toString();
  new android.app.AlertDialog.Builder(a).setTitle("Open installed app").setItems(labels,(d,i)->{
   ActivityInfo target=choices.get(i).activityInfo;
   launch(a,new Intent(launcher).setClassName(target.packageName,target.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  }).setNegativeButton("Cancel",null).show();
 }
}
