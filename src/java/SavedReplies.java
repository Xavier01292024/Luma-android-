package app.a17.assistant;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

final class SavedReplies {
 private static final String STORE="saved_replies";
 private static final int MAX_ITEMS=100;
 private static final int MAX_REPLY_LENGTH=32000;

 private static SharedPreferences store(Context context){
  return context.getSharedPreferences(STORE,Context.MODE_PRIVATE);
 }

 static void save(MainActivity activity,String question,String reply){
  if(reply.trim().isEmpty())return;
  if(reply.length()>MAX_REPLY_LENGTH){
   Chats.toast(activity,"Reply is too long to save. Copy the passage you need.");
   return;
  }
  SharedPreferences preferences=store(activity);
  String prompt=Chats.showQuestion(question);
  for(Entry entry:load(preferences)){
   if(entry.prompt.equals(prompt)&&entry.reply.equals(reply)){
    Chats.toast(activity,"Reply is already saved");
    return;
   }
  }
  if(preferences.getAll().size()>=MAX_ITEMS){
   Chats.toast(activity,"Saved Replies is full. Remove an older reply first.");
   return;
  }
  try{
   JSONObject entry=new JSONObject().put("prompt",prompt).put("reply",reply)
    .put("savedAt",System.currentTimeMillis());
   preferences.edit().putString(UUID.randomUUID().toString(),entry.toString()).apply();
   Chats.toast(activity,"Saved on this device");
  }catch(JSONException failure){
   Chats.toast(activity,"Could not save this reply");
  }
 }

 static void open(MainActivity activity){
  new Library(activity).show();
 }

 private static ArrayList<Entry> load(SharedPreferences preferences){
  ArrayList<Entry> entries=new ArrayList<>();
  for(Map.Entry<String,?> stored:preferences.getAll().entrySet()){
   if(!(stored.getValue() instanceof String))continue;
   try{
    JSONObject entry=new JSONObject((String)stored.getValue());
    entries.add(new Entry(stored.getKey(),entry.getString("prompt"),
     entry.getString("reply"),entry.getLong("savedAt")));
   }catch(JSONException malformed){
    android.util.Log.w("LumaSavedReplies","Could not read a saved reply");
   }
  }
  entries.sort(Comparator.comparingLong((Entry entry)->entry.savedAt).reversed());
  return entries;
 }

 private static final class Entry {
  final String id,prompt,reply;
  final long savedAt;
  Entry(String id,String prompt,String reply,long savedAt){
   this.id=id;
   this.prompt=prompt;
   this.reply=reply;
   this.savedAt=savedAt;
  }
  String label(){
   String title=prompt.trim().replaceAll("\\s+"," ");
   if(title.isEmpty())title=reply.trim().replaceAll("\\s+"," ");
   return Chats.clip(title,72)+"\n"+java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(savedAt));
  }
 }

 private static final class Library {
  final MainActivity activity;
  final SharedPreferences preferences;
  final ArrayList<Entry> matches=new ArrayList<>();
  final ArrayAdapter<String> adapter;
  final EditText search;
  final TextView status;
  final LinearLayout content;
  ArrayList<Entry> entries;

  Library(MainActivity activity){
   this.activity=activity;
   preferences=store(activity);
   entries=load(preferences);
   content=NativeUi.column(activity);
   int padding=Chats.dp(content,16);
   content.setPadding(padding,0,padding,padding);
   search=new EditText(activity);
   search.setHint("Search saved replies");
   search.setSingleLine(true);
   content.addView(search);
   status=new TextView(activity);
   status.setPadding(0,padding,0,padding);
   content.addView(status);
   ListView list=new ListView(activity);
   content.addView(list,new LinearLayout.LayoutParams(-1,Chats.dp(content,240)));
   adapter=new ArrayAdapter<>(activity,android.R.layout.simple_list_item_1);
   list.setAdapter(adapter);
   list.setOnItemClickListener((parent,view,index,id)->preview(matches.get(index)));
   search.addTextChangedListener(new TextWatcher(){
    public void beforeTextChanged(CharSequence text,int start,int count,int after){}
    public void onTextChanged(CharSequence text,int start,int before,int count){filter();}
    public void afterTextChanged(Editable text){}
   });
  }

  void show(){
   filter();
   new AlertDialog.Builder(activity).setTitle("Saved replies").setView(content)
    .setNegativeButton("Close",null).show();
  }

  void filter(){
   String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
   matches.clear();
   ArrayList<String> labels=new ArrayList<>();
   for(Entry entry:entries){
    if(!query.isEmpty()&&!entry.prompt.toLowerCase(Locale.ROOT).contains(query)
       &&!entry.reply.toLowerCase(Locale.ROOT).contains(query))continue;
    matches.add(entry);
    labels.add(entry.label());
   }
   adapter.setNotifyOnChange(false);
   adapter.clear();
   adapter.addAll(labels);
   adapter.notifyDataSetChanged();
   status.setText(matches.isEmpty()
    ?entries.isEmpty()?"Save a reply from its More menu.":"No matching replies."
    :matches.size()+" saved "+(matches.size()==1?"reply":"replies"));
  }

  void preview(Entry entry){
   TextView text=new TextView(activity);
   int padding=Chats.dp(text,16);
   text.setPadding(padding,0,padding,padding);
   text.setText(entry.prompt.isEmpty()?entry.reply:entry.prompt+"\n\n"+entry.reply);
   text.setTextIsSelectable(true);
   ScrollView scroll=new ScrollView(activity);
   scroll.addView(text);
   new AlertDialog.Builder(activity).setTitle("Saved reply").setView(scroll)
    .setNegativeButton("Back",null)
    .setNeutralButton("Remove",(dialog,which)->confirmRemoval(entry))
    .setPositiveButton("Copy reply",(dialog,which)->NativeUi.copy(activity,"Luma saved reply",entry.reply))
    .show();
  }

  void confirmRemoval(Entry entry){
   new AlertDialog.Builder(activity).setTitle("Remove saved reply?")
    .setNegativeButton("Keep",null)
    .setPositiveButton("Remove",(dialog,which)->{
     preferences.edit().remove(entry.id).apply();
     entries.remove(entry);
     filter();
    }).show();
  }
 }
}
