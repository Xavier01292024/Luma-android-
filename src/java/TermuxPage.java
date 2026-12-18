package app.a17.assistant;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

public final class TermuxPage extends Activity {
 private static java.lang.ref.WeakReference<TermuxPage> activeAgent=new java.lang.ref.WeakReference<>(null);
 static boolean agentActive(){TermuxPage page=activeAgent.get();return page!=null&&page.agentRunning;}
 static void stopCurrent(){TermuxPage page=activeAgent.get();if(page!=null)page.stopAgent(true);}
 private static final String TERMUX="com.termux";
 private static final String RUN_PERMISSION=TERMUX+".permission.RUN_COMMAND";
 private static final int REQUEST_RUN=828;
 private static final java.util.Map<String,String[]> LOCAL_CHECKS=new java.util.LinkedHashMap<>();
 static{
  LOCAL_CHECKS.put("working_directory",new String[]{"pwd"});
  LOCAL_CHECKS.put("installed_packages",new String[]{"apt","list","--installed"});
  LOCAL_CHECKS.put("java_version",new String[]{"java","-version"});
  LOCAL_CHECKS.put("python_version",new String[]{"python","--version"});
  LOCAL_CHECKS.put("git_version",new String[]{"git","--version"});
  LOCAL_CHECKS.put("battery_status",new String[]{"termux-battery-status"});
 }
 static String[] localCheck(String id){
  String[] check=LOCAL_CHECKS.get(id);
  return check==null?null:check.clone();
 }
 private enum MotoAction {
  ADB_DETECT("Detect Android / ADB","termux-adb","devices","-l"),
  FASTBOOT_DETECT("Detect Fastboot","termux-fastboot","devices"),
  ADB_INFO("Read Android model","termux-adb","-d","shell","getprop","ro.product.model"),
  CHIPSET("Read Android SoC model","termux-adb","-d","shell","getprop","ro.soc.model"),
  FASTBOOT_INFO("Read Fastboot product","termux-fastboot","getvar","product"),
  FASTBOOT_LOCK("Read bootloader lock status","termux-fastboot","getvar","unlocked"),
  FASTBOOT_VERSION("Read bootloader version","termux-fastboot","getvar","version-bootloader"),
  FASTBOOT_MODE("Read userspace Fastboot mode","termux-fastboot","getvar","is-userspace"),
  REBOOT_FASTBOOT("Reboot to Fastboot","termux-adb","-d","reboot","bootloader"),
  BATTERY("Read battery status","termux-battery-status");
  final String title,tool;
  final String[] arguments;
  MotoAction(String title,String tool,String... arguments){
   this.title=title;this.tool=tool;this.arguments=arguments;
  }
  String command(){return tool+" "+String.join(" ",arguments);}
 }
 private MotoAction pendingPermission;
 private String pendingSideloadPath;
 private EditText sideloadPath;
 private String resultAction;
 private String resultNonce;
 private String task,feedback="",lastCommand="",previousResult="";
 private volatile boolean agentRunning,thinking;
 private volatile boolean agentInInference;
 private int runGeneration,commandNumber;
 private java.util.concurrent.Future<?> agentWork;
 private TextView agentStatus;
 private EditText agentGoal;
 private final BroadcastReceiver agentResults=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(!agentRunning||!resultAction.equals(intent.getAction())||!java.util.Objects.equals(resultNonce,intent.getStringExtra("luma_nonce")))return;
   resultNonce=null;
   Bundle result=intent.getBundleExtra("result");
   if(result==null){finishAgent("Termux returned no result.");return;}
   String output=result.getString("stdout","");
   String errors=result.getString("stderr","");
   int exit=result.getInt("exitCode",-1);
   int error=result.getInt("err",-1);
   String errorMessage=result.getString("errmsg","");
   String signature=lastCommand+"\n"+exit+"\n"+error+"\n"+output+"\n"+errors+"\n"+errorMessage;
   if(signature.equals(previousResult)){
    finishAgent("Stopped planning after the same command returned the same result twice. Review the Termux session or clarify the task.");
    return;
   }
   previousResult=signature;
   feedback="Command: "+Chats.clip(lastCommand,800)+"\nExit code: "+exit+"\nTermux error: "+error+" "+errorMessage
    +"\nOutput:\n"+Chats.clip(output,1200)+(errors.isEmpty()?"":"\nErrors:\n"+Chats.clip(errors,400));
   agentStatus.setText("Command finished. Luma is reviewing the result.\n"+feedback);
   FloatWindow.termuxUpdate("Reviewing Termux result");
   nextAgentStep();
  }
 };
 static void open(Context context,String text){
  Intent launch=new Intent(context,TermuxPage.class).putExtra("text",text);
  if(!(context instanceof Activity))launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  context.startActivity(launch);
 }
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout page=NativeUi.page(this,"Termux",this::finish);
  resultAction=getPackageName()+".TERMUX_RESULT."+java.util.UUID.randomUUID().toString();
  IntentFilter callback=new IntentFilter(resultAction);
  if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(agentResults,callback,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(agentResults,callback);
  NativeUi.button(page,"Connect to Termux",this::showSetup);
  LinearLayout agent=NativeUi.card(page,"Luma terminal agent");
  NativeUi.note(agent,"Ask Luma to check installed packages, the working directory, tool versions or battery status in Termux.");
  agentGoal=new EditText(this);agentGoal.setMinLines(2);agentGoal.setMaxLines(5);
  agentGoal.setTextColor(-1);agentGoal.setHintTextColor(0xffaab7b2);
  agentGoal.setHint("Describe the terminal task");
  agentGoal.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(600)});
  agent.addView(agentGoal,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout agentButtons=NativeUi.row(agent);
  NativeUi.button(agentButtons,"Start task",this::startAgent);
  NativeUi.button(agentButtons,"Stop planning",()->stopAgent(true));
  agentStatus=NativeUi.note(agent,"Ready");
  agentStatus.setTextIsSelectable(true);
  LinearLayout terminal=NativeUi.card(page,"Local terminal");
  NativeUi.note(terminal,"Review the text below, then copy it and paste it into Termux when you’re ready.");
  EditText text=new EditText(this);
  text.setText(getIntent().getStringExtra("text"));text.setHint("Terminal text");
  text.setMinLines(3);text.setMaxLines(9);
  terminal.addView(text);
  NativeUi.button(terminal,"Copy text",()->{
   if(text.length()==0){text.setError("Enter text to copy");return;}
   NativeUi.copy(this,"Termux",text.getText().toString());
  });
  LinearLayout saved=NativeUi.card(page,"Saved commands");
  NativeUi.note(saved,"Save a command from the text box for quick access. Saved commands stay on this phone.");
  LinearLayout entries=NativeUi.column(this);saved.addView(entries);
  NativeUi.button(terminal,"Save text as command",()->{
   String command=text.getText().toString().trim();
   if(command.isEmpty()){text.setError("Enter a command first");return;}
   if(command.length()>32000){text.setError("Use at most 32,000 characters");return;}
   org.json.JSONArray commands=readCommands();
   commands.put(command);
   getSharedPreferences("luma_termux_commands",0).edit().putString("commands",commands.toString()).apply();
   showCommands(entries,text);
   Chats.toast(this,"Command saved");
  });
  showCommands(entries,text);
  NativeUi.button(terminal,"Open Termux",this::openTermux);
  NativeUi.note(terminal,"Scan installed packages in Termux, then share the output with Luma to ask about available commands.");
  NativeUi.button(terminal,"Copy package scan command",()->NativeUi.copy(this,"Termux package scan","pkg list-installed"));
  NativeUi.button(terminal,"Inspect USB / OTG",()->OtgPage.open(this));
  LinearLayout moto=NativeUi.card(page,"Moto over USB OTG");
  NativeUi.note(moto,"Use Detect Fastboot when the Moto is at the bootloader. ADB requires Android to be running and USB debugging approved.");
  NativeUi.note(moto,"Read Fastboot product identifies the product reported by the bootloader. Lock status and other fields depend on the connected device.");
  for(MotoAction action:MotoAction.values())
   if(action!=MotoAction.BATTERY)NativeUi.button(moto,action.title,()->review(action));
  LinearLayout sideload=NativeUi.card(page,"USB sideload");
  NativeUi.note(sideload,"Photo: Motorola moto g 5G (2024), XT2417-1 / fogo. The photographed screen is Secure Fastboot with a locked bootloader.");
  NativeUi.note(sideload,"From Fastboot, use the volume keys to highlight Recovery mode and Power to select it. In recovery choose Apply update from ADB, then detect the device in Termux.");
  NativeUi.note(sideload,"For a manufacturer-approved recovery update ZIP, start Apply update from ADB in the Moto's recovery. Fastboot mode cannot receive an ADB sideload. This does not remove a screen lock.");
  NativeUi.note(sideload,"Install termux-adb, grant Termux access to the ZIP, and enter its absolute path on this phone. Only use an update intended for the exact Moto model.");
  NativeUi.note(sideload,"In the picker, browse Internal storage to the ZIP. Termux also needs shared-storage access to read it.");
  sideloadPath=new EditText(this);
  sideloadPath.setSingleLine(true);sideloadPath.setTextColor(-1);sideloadPath.setHintTextColor(0xffaab7b2);
  sideloadPath.setHint("/storage/emulated/0/Download/update.zip");
  if(state!=null)sideloadPath.setText(state.getString("sideload_path",""));
  sideload.addView(sideloadPath,new LinearLayout.LayoutParams(-1,-2));
  NativeUi.button(sideload,"Choose update ZIP",()->{
   Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
   try{startActivityForResult(pick,86);}catch(RuntimeException unavailable){Chats.toast(this,"File picker unavailable");}
  });
  NativeUi.button(sideload,"Copy sideload command",()->{
   String file=sideloadPath.getText().toString().trim();
   if(!file.startsWith("/")||!file.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")){
    sideloadPath.setError("Enter the absolute path to an update ZIP");return;
   }
   String quoted="'"+file.replace("'","'\\''")+"'";
   NativeUi.copy(this,"ADB sideload","termux-adb -d sideload "+quoted);
  });
  NativeUi.button(sideload,"Detect recovery sideload",()->review(MotoAction.ADB_DETECT));
  NativeUi.button(sideload,"Run sideload in Termux",()->{
   String file=sideloadPath.getText().toString().trim();
   if(!file.startsWith("/")||!file.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")){
    sideloadPath.setError("Enter the absolute path to an update ZIP");return;
   }
   runSideload(file);
  });
  NativeUi.button(sideload,"Open Termux for sideload",this::openTermux);
  NativeUi.button(moto,"Install termux-adb and termux-fastboot",()->LumaBrowser.open(this,"https://github.com/nohajc/termux-adb#installation"));
  NativeUi.button(moto,"Termux integration setup",this::showSetup);
  LinearLayout help=NativeUi.card(page,"Termux:API");
  NativeUi.note(help,"Install Termux and Termux:API from the same official source so signatures match. Install the termux-api package inside Termux, then use termux-battery-status to check API access on this phone.");
  NativeUi.button(help,"Copy API setup commands",()->NativeUi.copy(this,"Termux:API setup","pkg install termux-api\ntermux-battery-status"));
  NativeUi.button(help,"Try battery status",()->review(MotoAction.BATTERY));
  NativeUi.button(help,"Official Termux:API guide",()->LumaBrowser.open(this,"https://wiki.termux.com/wiki/Termux:API"));
  LinearLayout community=NativeUi.card(page,"Community packages");
  NativeUi.button(community,"Termux User Repository",()->LumaBrowser.open(this,"https://github.com/termux-user-repository/tur"));
  NativeUi.button(community,"USB ADB and Fastboot for Android",()->LumaBrowser.open(this,"https://github.com/nohajc/termux-adb"));
  NativeUi.note(community,"For a MediaTek Moto, use standard USB diagnostics or a recovery update approved for its exact model.");
 }

 private void startAgent(){
  if(agentActive()){Chats.toast(this,"A terminal task is already active");return;}
  String goal=agentGoal.getText().toString().trim();
  if(goal.isEmpty()){agentGoal.setError("Describe the task");return;}
  if(getPackageManager().getLaunchIntentForPackage(TERMUX)==null){Chats.toast(this,"Install Termux first");return;}
  if(checkSelfPermission(RUN_PERMISSION)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{RUN_PERMISSION},85);return;
  }
  if(MainActivity.engine==null||!MainActivity.engine.ready()||MainActivity.worker==null){
   Chats.toast(this,"Open Luma and download a local model first");return;
  }
  task=goal;feedback="No commands have run yet.";previousResult="";agentRunning=true;activeAgent=new java.lang.ref.WeakReference<>(this);commandNumber=0;runGeneration++;
  nextAgentStep();
 }

 private void nextAgentStep(){
  if(!agentRunning)return;
  final int generation=runGeneration;
  final String prompt="Choose a local diagnostic from "+LOCAL_CHECKS.keySet()+". Reply with one JSON object. "
   +"Use {\"check\":\"working_directory\"} or another listed diagnostic ID. "
   +"After a result, summarize it with {\"done\":true,\"summary\":\"...\"}. "
   +"For unsupported requests use the same done object to explain which checks are available.\n"
   +"Task: "+task+"\nLast command result: "+feedback;
  agentStatus.setText("Luma is deciding the next command…");
  FloatWindow.termuxUpdate("Planning a Termux command");
  thinking=true;
  agentWork=MainActivity.worker.submit(()->{
   try{
    if(!agentRunning||Thread.currentThread().isInterrupted())return;
    agentInInference=true;
    if(MainActivity.engine.ready(Model.CODER)&&MainActivity.engine.selected()!=Model.CODER)
     MainActivity.engine.select(Model.CODER);
    if(!agentRunning||Thread.currentThread().isInterrupted())return;
    String response=MainActivity.engine.infer(prompt).trim();
    String json=Chats.source(response);
    JSONObject decision=new JSONObject(json);
    runOnUiThread(()->{
     if(!agentRunning||generation!=runGeneration)return;
     thinking=false;
     if(decision.optBoolean("done",false)){
      String summary=decision.optString("summary","Task ended.");
      finishAgent((commandNumber==0?"No command ran. Luma reports: ":"Luma reports: ")+summary);return;
     }
     String[] check=localCheck(decision.optString("check",""));
     if(check==null){
      finishAgent("Choose a package, directory, version or battery check.");return;
     }
     executeAgent(check);
    });
   }catch(Exception error){
    runOnUiThread(()->{
     if(agentRunning&&generation==runGeneration)finishAgent("Luma could not create a command. Try again or choose a stronger local model.");
    });
   }finally{agentInInference=false;}
  });
 }

 private void executeAgent(String[] check){
  lastCommand=String.join(" ",check);
  resultNonce=java.util.UUID.randomUUID().toString();
  Intent callback=new Intent(resultAction).setPackage(getPackageName()).putExtra("luma_nonce",resultNonce);
  int flags=PendingIntent.FLAG_ONE_SHOT|PendingIntent.FLAG_CANCEL_CURRENT;
  if(android.os.Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
  PendingIntent reply=PendingIntent.getBroadcast(this,++commandNumber,callback,flags);
  Intent run=new Intent(TERMUX+".RUN_COMMAND").setClassName(TERMUX,TERMUX+".app.RunCommandService")
   .putExtra(TERMUX+".RUN_COMMAND_PATH","/data/data/com.termux/files/usr/bin/"+check[0])
   .putExtra(TERMUX+".RUN_COMMAND_ARGUMENTS",java.util.Arrays.copyOfRange(check,1,check.length))
   .putExtra(TERMUX+".RUN_COMMAND_WORKDIR","/data/data/com.termux/files/home")
   .putExtra(TERMUX+".RUN_COMMAND_BACKGROUND",false)
   .putExtra(TERMUX+".RUN_COMMAND_PENDING_INTENT",reply);
  try{
   if(startService(run)==null)throw new IllegalStateException("Termux did not start.");
   agentStatus.setText("Running in Termux:\n"+lastCommand);
   FloatWindow.termuxUpdate("Running in Termux: "+lastCommand);
   final String waitingFor=resultNonce;
   agentStatus.postDelayed(()->{
    if(agentRunning&&java.util.Objects.equals(waitingFor,resultNonce))
     agentStatus.setText("Waiting for Termux to finish. Open Termux to inspect the session.");
   },90000);
   openTermux();
  }catch(RuntimeException error){
   reply.cancel();resultNonce=null;finishAgent("Termux could not start the command. Check Termux integration settings.");
  }
 }

 private void finishAgent(String status){
  agentRunning=false;thinking=false;resultNonce=null;
  if(activeAgent.get()==this)activeAgent.clear();
  agentStatus.setText(status);
  FloatWindow.termuxUpdate(status);
 }

 private void stopAgent(boolean show){
  boolean wasRunning=agentRunning;
  agentRunning=false;runGeneration++;resultNonce=null;
  if(activeAgent.get()==this)activeAgent.clear();
  if(thinking&&agentWork!=null){
   agentWork.cancel(true);
   if(agentInInference&&MainActivity.engine!=null&&MainActivity.engine.process!=null)MainActivity.engine.process.destroy();
  }
  thinking=false;
  if(show&&wasRunning){
   agentStatus.setText("Planning stopped. A command already running in Termux may continue there.");
   FloatWindow.termuxUpdate("Termux planning stopped");
  }
  if(!show&&wasRunning)FloatWindow.termuxUpdate("Termux planning stopped; an active command may continue.");
 }

 private org.json.JSONArray readCommands(){
  try{return new org.json.JSONArray(getSharedPreferences("luma_termux_commands",0).getString("commands","[]"));}
  catch(org.json.JSONException invalid){return new org.json.JSONArray();}
 }

 private void showCommands(LinearLayout entries,EditText editor){
  entries.removeAllViews();
  org.json.JSONArray commands=readCommands();
  if(commands.length()==0)NativeUi.note(entries,"No saved commands yet.");
  for(int i=0;i<commands.length();i++){
   final int index=i;
   String command=commands.optString(i);
   String title=command.replace('\n',' ').trim();
   if(title.length()>60)title=title.substring(0,57)+"…";
   LinearLayout card=NativeUi.card(entries,"");
   NativeUi.note(card,title);
   LinearLayout buttons=NativeUi.row(card);
   NativeUi.button(buttons,"Use",()->{editor.setText(command);editor.setSelection(editor.length());});
   NativeUi.button(buttons,"Copy",()->NativeUi.copy(this,"Termux command",command));
   NativeUi.button(buttons,"Delete",()->{
    org.json.JSONArray current=readCommands();
    if(index>=current.length()||!command.equals(current.optString(index))){showCommands(entries,editor);return;}
    current.remove(index);
    getSharedPreferences("luma_termux_commands",0).edit().putString("commands",current.toString()).apply();
    showCommands(entries,editor);
   });
  }
 }

 private void review(MotoAction action){
  String message=action.command();
  if(action==MotoAction.REBOOT_FASTBOOT)
   message+="\n\nThis restarts the single USB-connected, authorized Android phone into Fastboot. Check that the Moto is the only USB debugging device.";
  new AlertDialog.Builder(this).setTitle(action.title).setMessage(message)
   .setNegativeButton("Cancel",null)
   .setNeutralButton("Copy command",(dialog,which)->NativeUi.copy(this,"Moto OTG command",action.command()))
   .setPositiveButton("Run in Termux",(dialog,which)->run(action)).show();
 }

 static void showConnectionSetup(Activity activity){
  new AlertDialog.Builder(activity).setTitle("Connect Luma to Termux")
   .setMessage("In Termux, set allow-external-apps=true in ~/.termux/termux.properties and run termux-reload-settings. "
    +"In Android App info for Luma, open Permissions and allow Run commands in Termux. "
    +"If your phone groups custom permissions, check Additional permissions. Luma can also prompt the first time you run a supported command.")
   .setNegativeButton("Close",null)
   .setNeutralButton("Official guide",(dialog,which)->LumaBrowser.open(activity,"https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent"))
   .setPositiveButton("Android App info",(dialog,which)->{
    Intent settings=new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
     android.net.Uri.parse("package:"+activity.getPackageName()));
    try{activity.startActivity(settings);}
    catch(RuntimeException unavailable){Chats.toast(activity,"Open Android Settings → Apps → Luma → Permissions");}
   }).show();
 }

 private void showSetup(){showConnectionSetup(this);}

 static String primaryDocumentPath(String authority,String documentId){
  if(!"com.android.externalstorage.documents".equals(authority)||documentId==null||!documentId.startsWith("primary:"))return null;
  String relative=documentId.substring("primary:".length());
  if(relative.isEmpty()||relative.startsWith("/")||relative.indexOf('\\')>=0)return null;
  for(String part:relative.split("/",-1))if(part.isEmpty()||part.equals(".")||part.equals(".."))return null;
  if(!relative.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"))return null;
  return "/storage/emulated/0/"+relative;
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=86||result!=RESULT_OK||data==null||data.getData()==null)return;
  try{
   android.net.Uri uri=data.getData();
   String file=primaryDocumentPath(uri.getAuthority(),android.provider.DocumentsContract.getDocumentId(uri));
   if(file==null){sideloadPath.setError("Browse Internal storage, or enter the ZIP path");return;}
   sideloadPath.setText(file);
  }catch(RuntimeException invalid){sideloadPath.setError("Browse Internal storage, or enter the ZIP path");}
 }

 private void runSideload(String file){
  if(getPackageManager().getLaunchIntentForPackage(TERMUX)==null){Chats.toast(this,"Install Termux first");return;}
  if(checkSelfPermission(RUN_PERMISSION)!=PackageManager.PERMISSION_GRANTED){
   pendingSideloadPath=file;
   requestPermissions(new String[]{RUN_PERMISSION},86);
   return;
  }
  Intent command=new Intent(TERMUX+".RUN_COMMAND")
   .setClassName(TERMUX,TERMUX+".app.RunCommandService")
   .putExtra(TERMUX+".RUN_COMMAND_PATH","/data/data/com.termux/files/usr/bin/termux-adb")
   .putExtra(TERMUX+".RUN_COMMAND_ARGUMENTS",new String[]{"-d","sideload",file})
   .putExtra(TERMUX+".RUN_COMMAND_WORKDIR","/data/data/com.termux/files/home")
   .putExtra(TERMUX+".RUN_COMMAND_BACKGROUND",false);
  try{
   if(startService(command)==null){showSetup();return;}
   openTermux();
   Chats.toast(this,"Watch Termux and the Moto recovery for the result.");
  }catch(RuntimeException unavailable){showSetup();}
 }

 private void run(MotoAction action){
  if(getPackageManager().getLaunchIntentForPackage(TERMUX)==null){
   Chats.toast(this,"Install Termux before running this command.");
   return;
  }
  if(checkSelfPermission(RUN_PERMISSION)!=PackageManager.PERMISSION_GRANTED){
   pendingPermission=action;
   requestPermissions(new String[]{RUN_PERMISSION},84);
   return;
  }
  Intent command=new Intent(TERMUX+".RUN_COMMAND")
   .setClassName(TERMUX,TERMUX+".app.RunCommandService")
   .putExtra(TERMUX+".RUN_COMMAND_PATH","/data/data/com.termux/files/usr/bin/"+action.tool)
   .putExtra(TERMUX+".RUN_COMMAND_ARGUMENTS",action.arguments)
   .putExtra(TERMUX+".RUN_COMMAND_WORKDIR","/data/data/com.termux/files/home")
   .putExtra(TERMUX+".RUN_COMMAND_BACKGROUND",false);
  try{
   if(startService(command)==null){showSetup();return;}
   openTermux();
   Chats.toast(this,"Check Termux for the result and any USB permission prompt.");
  }catch(RuntimeException unavailable){showSetup();}
 }

 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){
  super.onRequestPermissionsResult(request,permissions,results);
  if(request==86){
   String file=pendingSideloadPath;pendingSideloadPath=null;
   if(file!=null&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)runSideload(file);
   else Chats.toast(this,"Termux command permission was not granted.");
   return;
  }
  if(request==85){
   if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)startAgent();
   else agentStatus.setText("Termux command permission was not granted.");
   return;
  }
  if(request!=84)return;
  MotoAction action=pendingPermission;
  pendingPermission=null;
  if(action==null)return;
  if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)review(action);
  else Chats.toast(this,"Permission unavailable. You can still copy the command.");
 }

 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(sideloadPath!=null)state.putString("sideload_path",sideloadPath.getText().toString());
 }

 private void openTermux(){
  Intent open=getPackageManager().getLaunchIntentForPackage("com.termux");
  if(open==null){
   Chats.toast(this,"Termux is not installed. Install it from its official distribution.");
   return;
  }
  try{startActivity(open);}
  catch(RuntimeException unavailable){Chats.toast(this,"Could not open Termux");}
 }

 @Override protected void onDestroy(){
  stopAgent(false);
  if(resultAction!=null)unregisterReceiver(agentResults);
  super.onDestroy();
 }
}
