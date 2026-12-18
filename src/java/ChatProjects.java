package app.a17.assistant;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class ChatProjects {
 static final String ACTIVE="chatProject";
 private static final String PROJECTS="chatProjects";
 private final MainActivity chat;

 private ChatProjects(MainActivity chat){this.chat=chat;}

 static void open(MainActivity chat){new ChatProjects(chat).home();}

 private SharedPreferences prefs(){return chat.getPreferences(0);}

 private JSONObject projects()throws JSONException{
  return new JSONObject(prefs().getString(PROJECTS,"{}"));
 }

 private AlertDialog page(String title,LinearLayout body){
  ScrollView scroll=new ScrollView(chat);
  scroll.addView(body);
  return new AlertDialog.Builder(chat).setTitle(title).setView(scroll).setNegativeButton("Close",null).create();
 }

 private LinearLayout body(){
  LinearLayout body=NativeUi.column(chat);
  int padding=NativeUi.dp(body,16);
  body.setPadding(padding,0,padding,padding);
  return body;
 }

 private void home(){
  try{
   JSONObject names=projects();
   JSONArray archive=Chats.archive(chat);
   LinearLayout content=body();
   AlertDialog page=page("Projects",content);
   NativeUi.button(content,"New project",()->editName(null,"",()->{page.dismiss();home();}));
   String active=prefs().getString(ACTIVE,"");
   if(!active.isEmpty()&&names.has(active))NativeUi.note(content,"Current chat · "+names.optString(active));
   if(names.length()==0)NativeUi.note(content,"Create a project, then move this chat or start a new one in it.");
   Iterator<String> ids=names.keys();
   while(ids.hasNext()){
    String id=ids.next();
    String name=names.getString(id);
    int count=0;
    for(int i=0;i<archive.length();i++)if(id.equals(group(archive.optJSONArray(i))))count++;
    NativeUi.button(content,name+" · "+count+" saved",()->{page.dismiss();project(id);});
   }
   NativeUi.button(content,"Unfiled chats",()->{page.dismiss();project("");});
   page.show();
  }catch(JSONException failure){Chats.toast(chat,"Could not read projects or chat history");}
 }

 private void project(String id){
  try{
   JSONObject names=projects();
   String name=id.isEmpty()?"Unfiled chats":names.getString(id);
   JSONArray archive=Chats.archive(chat);
   LinearLayout content=body();
   AlertDialog page=page(name,content);
   NativeUi.button(content,"‹ All projects",()->{page.dismiss();home();});
   NativeUi.button(content,"New chat here",()->{if(swap(id,-1))page.dismiss();});
   String active=prefs().getString(ACTIVE,"");
   if(id.equals(active)){
    NativeUi.button(content,"Return to current chat",()->{
     page.dismiss();
     if(chat.live.pages!=null)chat.live.pages.select(true);
    });
   }else{
    NativeUi.button(content,"Move current chat here",()->{
     prefs().edit().putString(ACTIVE,id).apply();
     page.dismiss();
     if(chat.live.pages!=null)chat.live.pages.select(true);
     Chats.toast(chat,"Current chat moved to "+name);
    });
   }
   NativeUi.button(content,"Move a saved chat here",()->pickArchive(id,page));
   for(int i=0;i<archive.length();i++){
    final int index=i;
    JSONArray item=archive.optJSONArray(i);
    if(item==null||item.length()==0||!id.equals(group(item)))continue;
    NativeUi.button(content,label(item),()->{if(swap(id,index))page.dismiss();});
   }
   if(!id.isEmpty()){
    NativeUi.button(content,"Rename project",()->editName(id,name,()->{page.dismiss();project(id);}));
    NativeUi.button(content,"Remove project",()->remove(id,name,page));
   }
   page.show();
  }catch(JSONException failure){Chats.toast(chat,"Could not open this project");}
 }

 private void pickArchive(String destination,AlertDialog parent){
  try{
   JSONArray archive=Chats.archive(chat);
   ArrayList<String> labels=new ArrayList<>();
   ArrayList<Integer> indices=new ArrayList<>();
   for(int i=0;i<archive.length();i++){
    JSONArray item=archive.optJSONArray(i);
    if(item==null||item.length()==0||destination.equals(group(item)))continue;
    labels.add(label(item));
    indices.add(i);
   }
   if(indices.isEmpty()){Chats.toast(chat,"No saved chats to move here");return;}
   new AlertDialog.Builder(chat).setTitle("Move a saved chat")
    .setItems(labels.toArray(new String[0]),(dialog,selected)->{
     try{
      archive.getJSONArray(indices.get(selected)).getJSONObject(0).put("project",destination);
      prefs().edit().putString("pastChats",archive.toString()).apply();
      parent.dismiss();
      project(destination);
     }catch(JSONException failure){Chats.toast(chat,"Could not move this chat");}
    }).setNegativeButton("Cancel",null).show();
  }catch(JSONException failure){Chats.toast(chat,"Could not read saved chats");}
 }

 private void editName(String id,String initial,Runnable finished){
  EditText field=new EditText(chat);
  field.setHint("Project name");
  field.setSingleLine(true);
  field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
  field.setText(initial);
  LinearLayout form=body();
  form.addView(field);
  AlertDialog dialog=new AlertDialog.Builder(chat).setTitle(id==null?"New project":"Rename project")
   .setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null).show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
   String name=field.getText().toString().trim();
   if(name.isEmpty()){field.setError("Enter a project name");return;}
   try{
    JSONObject names=projects();
    Iterator<String> keys=names.keys();
    while(keys.hasNext()){
     String other=keys.next();
     if(!other.equals(id)&&name.equalsIgnoreCase(names.optString(other))){
      field.setError("A project with this name already exists");return;
     }
    }
    names.put(id==null?UUID.randomUUID().toString():id,name);
    prefs().edit().putString(PROJECTS,names.toString()).apply();
    dialog.dismiss();
    finished.run();
   }catch(JSONException failure){Chats.toast(chat,"Could not save the project");}
  });
 }

 private void remove(String id,String name,AlertDialog page){
  new AlertDialog.Builder(chat).setTitle("Remove "+name+"?")
   .setMessage("Chats in this project will move to Unfiled chats.")
   .setNegativeButton("Keep",null).setPositiveButton("Remove",(dialog,which)->{
    try{
     JSONObject names=projects();
     JSONArray archive=Chats.archive(chat);
     for(int i=0;i<archive.length();i++){
      JSONArray item=archive.optJSONArray(i);
      if(id.equals(group(item)))item.getJSONObject(0).remove("project");
     }
     names.remove(id);
     SharedPreferences.Editor change=prefs().edit().putString(PROJECTS,names.toString()).putString("pastChats",archive.toString());
     if(id.equals(prefs().getString(ACTIVE,"")))change.remove(ACTIVE);
     change.apply();
     page.dismiss();home();
    }catch(JSONException failure){Chats.toast(chat,"Could not remove the project");}
   }).show();
 }

 private boolean swap(String destination,int index){
  if(chat.working||!chat.pendingSteps.isEmpty()){Chats.toast(chat,"Finish the current request first");return false;}
  try{Chats.swap(chat,Chats.archive(chat),index,destination);return true;}
  catch(JSONException failure){Chats.toast(chat,"Could not open this chat");return false;}
 }

 static String group(JSONArray chat){
  JSONObject first=chat==null?null:chat.optJSONObject(0);
  return first==null?"":first.optString("project");
 }

 private static String label(JSONArray chat){
  String text=Chats.showQuestion(chat.optJSONObject(0).optString("you")).trim().replace('\n',' ');
  return text.isEmpty()?"Saved chat":Chats.clip(text,65);
 }
}
