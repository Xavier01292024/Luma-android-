package app.a17.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

public final class IssueResearch extends Activity {
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private EditText issue;
 private LinearLayout results;
 private TextView status;
 private int searchId;

 static void open(Context context,String initialIssue){
  Intent intent=new Intent(context,IssueResearch.class).putExtra("issue",initialIssue);
  if(context instanceof MainActivity)LumaBrowser.rememberChat((MainActivity)context);
  if(!(context instanceof Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  context.startActivity(intent);
 }

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout page=NativeUi.page(this,"Research & fixes",this::finish);
  LinearLayout subject=NativeUi.card(page,"What went wrong?");
  issue=new EditText(this);
  issue.setHint("Example: Moto Fastboot detected but ADB is offline");
  issue.setTextColor(-1);issue.setHintTextColor(0xffaab7b2);
  issue.setMinLines(2);
  issue.setFilters(new InputFilter[]{new InputFilter.LengthFilter(420)});
  issue.setText(state==null?getIntent().getStringExtra("issue"):state.getString("issue",""));
  subject.addView(issue,new LinearLayout.LayoutParams(-1,-2));
  NativeUi.button(subject,"Ask Luma for alternatives",this::localPlan);

  LinearLayout online=NativeUi.card(page,"Search online");
  NativeUi.note(online,"The search sends the issue text you enter. Review it before searching.");
  NativeUi.button(online,"Find GitHub repositories",()->reviewSearch(true));
  NativeUi.button(online,"Find fixes and discussions",()->reviewSearch(false));
  status=NativeUi.note(online,"");
  status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
  results=NativeUi.column(this);
  page.addView(results);
 }

 private String question(){
  String text=issue.getText().toString().trim();
  if(text.isEmpty())issue.setError("Describe the issue first");
  return text;
 }

 private void localPlan(){
  String text=question();
  if(text.isEmpty())return;
  String prompt="Help me troubleshoot this issue using supported diagnostic and recovery steps. "
   +"Give the most likely cause, one next check, and two alternative paths if that check fails. "
   +"Distinguish observations from guesses. Do not assume a repair has already been performed.\n\nIssue: "+text;
  new AlertDialog.Builder(this).setTitle("Review troubleshooting draft")
   .setMessage(prompt).setNegativeButton("Cancel",null)
   .setPositiveButton("Add to chat",(dialog,which)->LumaBrowser.sendDraft(this,prompt,false)).show();
 }

 private void reviewSearch(boolean repo){
  String text=question();
  if(text.isEmpty())return;
  new AlertDialog.Builder(this).setTitle(repo?"Search public GitHub repositories?":"Search public fixes?")
   .setMessage(text).setNegativeButton("Cancel",null)
   .setPositiveButton("Search",(dialog,which)->{
    if(repo)searchRepositories(text);
    else LumaBrowser.open(this,"https://www.google.com/search?q="+encoded(text+" troubleshooting"));
   }).show();
 }

 private static String encoded(String text){
  try{return URLEncoder.encode(text,"UTF-8");}
  catch(java.io.UnsupportedEncodingException impossible){throw new IllegalStateException(impossible);}
 }

 private void searchRepositories(String text){
  int ticket=++searchId;
  results.removeAllViews();
  status.setText("Searching public GitHub repositories…");
  worker.execute(()->{
   try{
    JSONArray items=fetch(text);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed()||ticket!=searchId)return;
     status.setText(items.length()==0?"No matches. Try the device model, tool name, or a shorter description.":"Results from GitHub");
     for(int i=0;i<items.length();i++){
      JSONObject item=items.optJSONObject(i);
      if(item!=null)addRepository(item);
     }
    });
   }catch(IOException | org.json.JSONException failure){
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed()||ticket!=searchId)return;
     status.setText(failure.getMessage()==null?"Search unavailable. Check your connection and try again.":failure.getMessage());
     NativeUi.button(results,"Open GitHub search in Luma",()->LumaBrowser.open(this,"https://github.com/search?type=repositories&q="+encoded(text)));
    });
   }
  });
 }

 private static JSONArray fetch(String text)throws IOException,org.json.JSONException{
  URL url=new URL("https://api.github.com/search/repositories?per_page=10&q="+encoded(text));
  HttpURLConnection request=(HttpURLConnection)url.openConnection(Proxy.NO_PROXY);
  request.setRequestProperty("Accept","application/vnd.github+json");
  request.setRequestProperty("User-Agent","Luma-Android");
  request.setInstanceFollowRedirects(false);
  request.setConnectTimeout(9000);request.setReadTimeout(12000);
  try{
   int code=request.getResponseCode();
   if(code==403||code==429)throw new IOException("GitHub search is rate limited. Try the Browser search.");
   if(code==422)throw new IOException("GitHub could not use those search terms. Try a shorter query.");
   if(code!=200)throw new IOException("GitHub search is unavailable. Try the Browser search.");
   try(InputStream in=request.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
    byte[] chunk=new byte[8192];
    int size;
    while((size=in.read(chunk))!=-1){
     if(bytes.size()+size>750000)throw new IOException("GitHub response exceeded the search limit.");
     bytes.write(chunk,0,size);
    }
    return new JSONObject(bytes.toString("UTF-8")).getJSONArray("items");
   }
  }finally{request.disconnect();}
 }

 private void addRepository(JSONObject item){
  String repo=item.optString("full_name");
  if(!repo.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+"))return;
  String description=item.isNull("description")?"":item.optString("description");
  String stars=item.optInt("stargazers_count")+" stars";
  String language=item.isNull("language")?"":item.optString("language");
  LinearLayout result=NativeUi.card(results,repo);
  NativeUi.note(result,language.isEmpty()?stars:language+" · "+stars);
  if(!description.isEmpty())NativeUi.note(result,Chats.clip(description,240));
  TextView release=NativeUi.note(result,"");
  release.setTextIsSelectable(true);
  NativeUi.button(result,"Check latest release",()->checkRelease(repo,release));
  LinearLayout actions=NativeUi.row(result);
  NativeUi.button(actions,"View repository",()->LumaBrowser.open(this,"https://github.com/"+repo));
  NativeUi.button(actions,"Save ZIP",()->{
   try{
    String[] archive=Chats.archiveUrl(repo,"");
    Chats.downloadToLuma(this,archive[0],Chats.stamp()+"-"+Chats.safe(archive[1]));
   }catch(Exception unavailable){Chats.toast(this,"Could not prepare this repository download");}
  });
 }

 private void checkRelease(String repo,TextView output){
  output.setText("Checking GitHub releases…");
  int ticket=searchId;
  worker.execute(()->{
   String message;
   HttpURLConnection connection=null;
   try{
    connection=(HttpURLConnection)new URL("https://api.github.com/repos/"+repo+"/releases/latest").openConnection(Proxy.NO_PROXY);
    connection.setRequestProperty("Accept","application/vnd.github+json");
    connection.setRequestProperty("User-Agent","Luma-Android");
    connection.setInstanceFollowRedirects(false);
    connection.setConnectTimeout(9000);connection.setReadTimeout(12000);
    int code=connection.getResponseCode();
    if(code==404)throw new IOException("No published latest release found.");
    if(code==403||code==429)throw new IOException("GitHub rate limit reached. Try again later.");
    if(code!=200)throw new IOException("GitHub release lookup failed (HTTP "+code+").");
    try(InputStream input=connection.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
     byte[] buffer=new byte[8192];
     int count;
     while((count=input.read(buffer))!=-1){
      if(bytes.size()+count>750000)throw new IOException("Release response is too large.");
      bytes.write(buffer,0,count);
     }
     JSONObject data=new JSONObject(bytes.toString("UTF-8"));
     String tag=Chats.clip(data.optString("tag_name","unknown"),120);
     String published=Chats.clip(data.optString("published_at",""),40);
     message="Latest release: "+tag+(published.isEmpty()?"":"\nPublished: "+published);
    }
   }catch(IOException | org.json.JSONException failure){
    message=failure.getMessage()==null?"Release lookup unavailable.":failure.getMessage();
   }finally{
    if(connection!=null)connection.disconnect();
   }
   String result=message;
   runOnUiThread(()->{
    if(!isFinishing()&&!isDestroyed()&&ticket==searchId)output.setText(result);
   });
  });
 }

 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  state.putString("issue",issue.getText().toString());
 }

 @Override protected void onDestroy(){
  searchId++;
  worker.shutdownNow();
  super.onDestroy();
 }
}
