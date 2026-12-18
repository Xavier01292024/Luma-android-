package app.a17.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

public final class LumaHelp extends Activity {
 private static final String[][] FAQ={
  {"How do I start chatting offline?","Open Settings, choose a text model under Model & downloads, and download it once. Then open Chat and send a message. Chat inference runs on the phone."},
  {"How do I group conversations?","Open Projects from the Luma menu or the home workspace. Create a project, then open it and choose New chat here, Move current chat here, or Move a saved chat here. Removing a project moves its chats to Unfiled chats."},
  {"What conversations can Luma recall?","Chats are saved on this phone. Luma uses the current conversation for context. Previous chats remain in Previous chats and are used when you open one. The goal is generated from the first request in the conversation."},
  {"How do I use Hey Luma outside chat?","Open Settings → Voice and start wake listening. After minimizing Luma, say Hey Luma. Tap the wake notification to open chat or review the words you said after the phrase. Listening requires Android’s local speech engine and continues until stopped or Android ends the service."},
  {"How do I use Termux or direct OTG?","Open Modes → Termux for a reviewed clipboard handoff to the installed terminal. Open Modes → USB / OTG to detect the Moto and read supported Fastboot status directly from this phone."},
  {"How does the Termux agent work?","In Modes → Termux, ask for a directory, package or tool version check. With a downloaded local model and Termux command permission, Luma starts a visible session and summarizes the result. Stop planning ends the agent loop. A check already running may continue in Termux."},
  {"How do I control an allowed app?","Open Settings → Advanced → Screen & app controls. Enable Luma in Android Accessibility, enable floating app controls and select the apps to allow. Open an allowed app and tap Luma controls to see the buttons exposed on the current screen."},
  {"How do I identify the Moto in Fastboot?","Connect it to the A17 using a USB data cable and OTG adapter. In Modes → USB / OTG tap Start USB connection, approve the USB prompt and read the product field. Copy Fastboot results to share the status."},
  {"How does the floater handoff work?","Grant Display over other apps in Settings → Floater handoff. Minimize Luma to open the floater. It shares the main draft, chat and model job. Opening Luma rests the floater. Drag the floater to × to close it and stop background work."},
  {"How do I connect the emulator?","Start an Android emulator and the Luma bridge on the computer. Run adb reverse tcp:8765 tcp:8765 for the Android device running Luma. Open Modes → Emulator, paste the local bridge key, and tap Connect. Turn on controls to send taps or use the navigation buttons."},
  {"How do I point and talk?","Open Show & Tell from the composer’s + menu. Choose a camera, photo or screen. Tap an area of the preview to freeze that frame, then tap Talk. Luma describes the selected area with the local vision model. Clear point resumes the preview."},
  {"How do I view my phone screen or camera?","Open Modes → Live View. Choose Camera, Photo, or Share screen and grant the Android permission for that source. The preview works without a model. Download a vision model to describe a frame or get movement suggestions."},
  {"How do I research fixes?","Open Research & fixes. Describe the issue, then ask the local model for a troubleshooting draft or approve an online search. Open GitHub results in Luma Browser. Saving a repository or page asks for confirmation."},
  {"How do I open and use HTML?","Open Modes → Browser. Enter an HTTPS address or choose Open HTML. You can also open an HTML file from Android Files with Luma. Tap Use page in Luma to review an excerpt, or Save page to keep its text offline."},
  {"How do I use the coding workspace?","Open Coding workspace from Home. Create or import a file, then edit it or ask the local model about it. Run locally opens the console for JavaScript or MicroPython and previews HTML. Enter program input on separate lines before Run. JavaScript reads it with readLine(); MicroPython uses input(). Open a Java file and tap Compile Java to check the project. For a Luma Android starter project, choose Build Android APK and then Save APK. The built-in APK builder uses native Java views and a launcher activity."},
  {"How do I code locally?","Open Settings → Local coding. Choose a downloaded coding model, then open the coding workspace. Review the model's suggestions before applying them. Termux tools can be opened separately."},
  {"Where are my saved replies and notes?","Use a reply’s More menu to save it. Find these copies in Saved replies. Browser pages are in Reading list, and chat goals and notes are available from the Luma menu."},
  {"What happens when I tap Stop?","Stop cancels the current chat request and clears queued messages. In Emulator, controls are off until enabled. In Live View, Stop capture and Stop analysis control separate actions."},
  {"How do I get help with a control?","Press and hold a Luma button or switch to see what it does. Tap normally to use it."}
 };

 static void open(Context context){
  Intent intent=new Intent(context,LumaHelp.class);
  if(!(context instanceof Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  try{context.startActivity(intent);}
  catch(RuntimeException unavailable){Chats.toast(context,"Help is unavailable");}
 }

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  LinearLayout page=NativeUi.page(this,"Help & FAQs",this::finish);
  for(String[] item:FAQ){
   LinearLayout card=NativeUi.card(page,"");
   NativeUi.button(card,item[0],()->show(this,item[0],item[1]));
  }
 }

 static void attach(TextView view){
  if(view==null||view.isLongClickable())return;
  view.setOnLongClickListener(control->{
   String label=view.getText().toString().trim();
   if(label.isEmpty())label=view.getContentDescription()==null?"":view.getContentDescription().toString();
   if(label.isEmpty())return false;
   show(view.getContext(),label,instruction(label));
   return true;
  });
 }

 static void named(TextView view,String label){
  view.setOnLongClickListener(control->{show(view.getContext(),label,instruction(label));return true;});
 }

 static void showOptions(AlertDialog.Builder builder){
  AlertDialog dialog=builder.show();
  android.widget.ListView list=dialog.getListView();
  if(list==null)return;
  list.setOnItemLongClickListener((parent,row,index,id)->{
   Object item=parent.getItemAtPosition(index);
   if(item==null)return false;
   String label=item.toString();
   show(list.getContext(),label,instruction(label));
   return true;
  });
 }

 private static void show(Context context,String label,String text){
  Context owner=context;
  while(!(owner instanceof Activity)&&owner instanceof android.content.ContextWrapper){
   Context base=((android.content.ContextWrapper)owner).getBaseContext();
   if(base==null||base==owner)break;
   owner=base;
  }
  if(owner instanceof Activity&&!((Activity)owner).isFinishing()){
   new AlertDialog.Builder(owner).setTitle(label).setMessage(text).setPositiveButton("Done",null).show();
  }else Chats.toast(context,text);
 }

 private static String instruction(String label){
  String key=label.toLowerCase(Locale.ROOT);
  if(key.contains("research")||key.contains("alternatives"))return "Describe the issue, then review a local chat draft or approve a search for public fixes.";
  if(key.contains("project"))return "Group chats by topic. Open a project to start a chat there, move saved chats, or rename the project.";
  if(key.equals("modes")||key.contains("special modes"))return "Open separate Luma pages for Emulator, Live View, Device tools and Browser.";
  if(key.contains("emulator controls"))return "Turn this on to send taps, swipes or navigation buttons to the paired emulator.";
  if(key.contains("emulator"))return "View a paired Android emulator. Start the host bridge and enter its local key to connect.";
  if(key.contains("inspect frame"))return "Open the current emulator frame in Live View. A downloaded vision model can describe it.";
  if(key.contains("enlarge"))return "Switch between a larger live preview and the standard view.";
  if(key.contains("bridge settings")||key.equals("connect")||key.contains("connection help"))return "Check the host bridge, ADB reverse connection and local bridge key.";
  if(key.contains("show & tell"))return "Choose a capture source, point to an area in the preview, and ask about it with offline speech.";
  if(key.contains("live view")||key.contains("live vision"))return "Preview a photo, camera or screen. Use a downloaded vision model to describe the frame.";
  if(key.equals("camera"))return "Open a live camera preview. Android will ask for camera access when needed.";
  if(key.equals("photo"))return "Choose an image from your device and preview it in Luma.";
  if(key.contains("share screen"))return "Use Android’s picker to share an app or the whole display with Live View.";
  if(key.contains("stop capture"))return "End the current camera or screen capture.";
  if(key.contains("stop analysis"))return "Cancel the active vision model request.";
  if(key.equals("describe"))return "Ask the local vision model about the displayed frame.";
  if(key.contains("side question"))return "Use /btw followed by a question to get a separate answer without changing this conversation.";
  if(key.contains("reminder"))return "Use /schedule followed by a 24-hour time and a message. Enable Luma notifications to receive reminders.";
  if(key.contains("nearby"))return "Show and discover Luma devices on the same Wi-Fi while the discovery panel is open.";
  if(key.contains("next moves"))return "Enter a goal, then ask the vision model for suggestions as the view changes.";
  if(key.contains("floater"))return "Grant display-over-apps permission, then minimize Luma to hand off the shared chat.";
  if(key.contains("browser"))return "Open HTTPS pages or local HTML inside Luma.";
  if(key.contains("open html"))return "Choose an HTML document to open offline with browser scripts disabled.";
  if(key.contains("comparison")||key.contains("compare"))return "Pick two saved pages, edit the question and excerpts, then review the draft before sending.";
  if(key.contains("reading list")||key.contains("save page"))return "Save or find page text for offline reading and reuse in Luma chat.";
  if(key.contains("use page")||key.contains("chat draft")||key.contains("use text in luma"))return "Review the text first and add it to the chat composer when ready.";
  if(key.contains("saved repl")||key.contains("save reply"))return "Keep or find a searchable offline copy of a Luma reply.";
  if(key.contains("previous chats")||key.contains("conversations"))return "Open an earlier conversation and resume its messages, goal and draft.";
  if(key.contains("new chat")||key.contains("new conversation"))return "Start a blank conversation and keep the previous one in chat history.";
  if(key.contains("goal")||key.equals("workspace"))return "Save the goal, decisions and next steps for this conversation.";
  if(key.contains("continue"))return "Ask Luma for the next step using the current conversation.";
  if(key.contains("copy"))return "Put the selected text, address, or reply on your clipboard for pasting.";
  if(key.equals("paste"))return "Insert the clipboard text into the current input.";
  if(key.equals("send")||key.equals("queue"))return "Send the draft to the local model, or queue it if a chat reply is running.";
  if(key.startsWith("stop"))return "Cancel the active work shown on this screen.";
  if(key.contains("model")||key.contains("download"))return "Open the available downloads or start the selected download. A model download needs internet and storage.";
  if(key.contains("compile")||key.contains("class jar"))return "Compile the Java sources offline, review diagnostics, and export their class files as a JAR.";
  if(key.contains("coding")||key.contains("ide"))return "Open the coding workspace or hand a supported project file to an installed IDE.";
  if(key.contains("voice")||key.contains("dictate")||key.equals("talk"))return "Use Android speech input to add text to the composer. On-device support depends on your speech service.";
  if(key.contains("keyboard")||key.contains("gboard"))return "View or switch enabled Android keyboards.";
  if(key.contains("device tools")||key.contains("fastboot"))return "See connected devices, then review and approve a read-only diagnostic.";
  if(key.contains("plug")||key.contains("sign in"))return "Open sign-in for the selected integration.";
  if(key.contains("settings"))return "Open Luma or Android settings for the named feature.";
  if(key.contains("more")||key.contains("tools"))return "Open the list of actions available here.";
  if(key.contains("help")||key.contains("faq"))return "Open instructions for Luma’s main features.";
  if(key.contains("back"))return "Return to the previous screen or page.";
  if(key.equals("home"))return "Go to the home screen for this view.";
  if(key.contains("close")||key.contains("exit"))return "Close this panel.";
  return "Tap "+label+" to use this option. Find feature walkthroughs in Help & FAQs.";
 }
}
