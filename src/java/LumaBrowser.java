package app.a17.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Html;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import org.json.JSONTokener;

public final class LumaBrowser extends Activity {
 private static final int PICK_HTML=824;
 private static final int MAX_HTML_BYTES=1024*1024;
 private static final int MAX_EXCERPT=1050;
 private static WeakReference<MainActivity> chatHost=new WeakReference<>(null);
 private static String lastUrl,lastHtml,lastHtmlName,pendingDraft;
 private static boolean pendingNeedsQuestion;

 private LinearLayout root;
 private WebView page;
 private EditText address;
 private TextView status;
 private Button usePage,savePage,library,back,forward;
 private ReadingList readingList;
 private boolean local,privatePage,ready,failed;
 private int navigation;
 private String localText="",localName="";

 static void open(Context owner,String url){
  launch(owner,new Intent(owner,LumaBrowser.class).putExtra("url",url));
 }

 static void signIn(Context owner,String url){
  launch(owner,new Intent(owner,LumaBrowser.class).putExtra("url",url).putExtra("private",true));
 }

 static void preview(MainActivity owner,String name,String html){
  if(html.length()>131072){Chats.toast(owner,"HTML preview supports up to 128K characters");return;}
  launch(owner,new Intent(owner,LumaBrowser.class).putExtra("name",name).putExtra("html",html));
 }

 static void rememberChat(MainActivity main){
  if(!main.shared)chatHost=new WeakReference<>(main);
 }

 static void attachChat(MainActivity main){
  if(main.shared)return;
  rememberChat(main);
  String draft=pendingDraft;
  pendingDraft=null;
  if(draft!=null)appendDraft(main,draft,pendingNeedsQuestion);
 }

 static boolean isHtmlMime(String mime){
  return "text/html".equalsIgnoreCase(mime)||"application/xhtml+xml".equalsIgnoreCase(mime);
 }

 private static void launch(Context owner,Intent intent){
  if(owner instanceof MainActivity)rememberChat((MainActivity)owner);
  if(!(owner instanceof Activity))intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  try{owner.startActivity(intent);}
  catch(RuntimeException error){Chats.toast(owner,"Could not open Luma Browser");}
 }

 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);
  root=NativeUi.column(this);
  int padding=NativeUi.dp(root,10);
  root.setPadding(padding,padding,padding,padding);
  LinearLayout tabs=NativeUi.row(root);
  NativeUi.button(tabs,"‹ Luma",this::finish);
  Button browser=NativeUi.button(tabs,"Browser",()->address.requestFocus());
  Chats.primary(browser);
  browser.setTextColor(0xff09131c);

  LinearLayout addressRow=NativeUi.row(root);
  address=new EditText(this);
  address.setSingleLine(true);
  address.setTextColor(-1);
  address.setHintTextColor(0xffb9c8df);
  address.setHint("https://…");
  address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
  address.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
  addressRow.addView(address,new LinearLayout.LayoutParams(0,-2,1));
  addressRow.addView(Chats.button(this,"Go",v->navigate(address.getText().toString())));
  address.setOnEditorActionListener((view,action,event)->{
   if(action!=EditorInfo.IME_ACTION_GO)return false;
   navigate(address.getText().toString());
   return true;
  });

  LinearLayout controls=NativeUi.row(root);
  back=NativeUi.button(controls,"Back",()->{if(page.canGoBack())page.goBack();});
  forward=NativeUi.button(controls,"Forward",()->{if(page.canGoForward())page.goForward();});
  NativeUi.button(controls,"Open HTML",this::pickHtml);
  readingList=new ReadingList(this);
  library=NativeUi.button(controls,"Reading list",readingList::open);
  status=NativeUi.note(root,"Enter an HTTPS address or open an HTML file.");
  status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  page=createViewer();
  root.addView(page,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout pageTools=NativeUi.row(root);
  usePage=NativeUi.button(pageTools,"Use page in Luma",()->capture(false));
  savePage=NativeUi.button(pageTools,"Save page",()->capture(true));
  setContentView(root);
  Chats.borders(getWindow(),root,10);
  root.setFocusableInTouchMode(true);
  root.requestFocus();
  updateControls();

  Intent input=getIntent();
  privatePage=input.getBooleanExtra("private",false);
  updateControls();
  String html=input.getStringExtra("html");
  if(html!=null)showLocal(input.getStringExtra("name"),html);
  else if(input.getData()!=null)readLocal(input.getData());
  else if(saved!=null&&saved.getString("url")!=null)navigate(saved.getString("url"));
  else if(input.getStringExtra("url")!=null)navigate(input.getStringExtra("url"));
  else if(lastHtml!=null)showLocal(lastHtmlName,lastHtml);
  else if(lastUrl!=null)navigate(lastUrl);
 }

 private WebView createViewer(){
  WebView viewer=new WebView(this);
  WebSettings settings=viewer.getSettings();
  settings.setAllowFileAccess(false);
  settings.setAllowContentAccess(false);
  settings.setAllowFileAccessFromFileURLs(false);
  settings.setAllowUniversalAccessFromFileURLs(false);
  settings.setJavaScriptCanOpenWindowsAutomatically(false);
  settings.setSupportMultipleWindows(false);
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  settings.setSafeBrowsingEnabled(true);
  settings.setUseWideViewPort(true);
  settings.setLoadWithOverviewMode(true);
  android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(viewer,false);
  viewer.setDownloadListener((url,agent,disposition,mime,size)->{
   if(viewer==page&&!local)offerDownload(url,disposition,mime);
  });
  viewer.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){
    return view!=page||local||https(request.getUrl().toString())==null;
   }
   @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon){
    if(view!=page||local)return;
    navigation++;
    ready=false;
    failed=false;
    status.setText("Loading…");
    updateControls();
   }
   @Override public void onPageFinished(WebView view,String url){
    if(view!=page||local||!url.equals(view.getUrl()))return;
    address.setText(url);
    ready=!failed&&https(url)!=null;
    if(ready){
     status.setText(privatePage?"Sign-in tab":Uri.parse(url).getHost());
     if(!privatePage){lastUrl=url;lastHtml=null;lastHtmlName=null;}
    }
    updateControls();
   }
   @Override public void onReceivedError(WebView view,WebResourceRequest request,WebResourceError error){
    if(view!=page||local||!request.isForMainFrame())return;
    failed=true;
    ready=false;
    status.setText("Could not load the page. Check the address and connection.");
    updateControls();
   }
  });
  return viewer;
 }

 private static String https(String value){
  try{return Chats.address(value);}
  catch(Exception invalid){return null;}
 }

 static java.util.ArrayList<String> replyLinks(String reply){
  java.util.LinkedHashSet<String> links=new java.util.LinkedHashSet<>();
  java.util.regex.Matcher match=android.util.Patterns.WEB_URL.matcher(reply);
  while(links.size()<20&&match.find()){
   String candidate=match.group();
   int opens=0,closes=0;
   for(int i=0;i<candidate.length();i++){
    if(candidate.charAt(i)=='(')opens++;
    if(candidate.charAt(i)==')')closes++;
   }
   while(closes>opens&&candidate.endsWith(")")){
    candidate=candidate.substring(0,candidate.length()-1);
    closes--;
   }
   String url=https(candidate);
   if(url!=null)links.add(url);
  }
  return new java.util.ArrayList<>(links);
 }

 static void chooseLink(MainActivity main,java.util.ArrayList<String> links){
  if(links.size()==1){open(main,links.get(0));return;}
  new AlertDialog.Builder(main).setTitle("Open in Luma Browser")
   .setItems(links.toArray(new String[0]),(dialog,index)->open(main,links.get(index)))
   .setNegativeButton("Cancel",null).show();
 }

 void navigate(String value){
  String url=https(value.trim());
  if(url==null){
   address.setError("Enter a full HTTPS address");
   return;
  }
  if(local)replaceViewer();
  local=false;
  ready=false;
  failed=false;
  page.getSettings().setBlockNetworkLoads(false);
  page.getSettings().setJavaScriptEnabled(true);
  page.getSettings().setDomStorageEnabled(true);
  address.setText(url);
  ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
  address.clearFocus();
  status.setText("Loading…");
  updateControls();
  page.loadUrl(url);
 }

 private void replaceViewer(){
  int index=root.indexOfChild(page);
  root.removeView(page);
  page.stopLoading();
  page.destroy();
  page=createViewer();
  root.addView(page,index,new LinearLayout.LayoutParams(-1,0,1));
  navigation++;
 }

 private void offerDownload(String url,String disposition,String mime){
  String address=https(url);
  if(address==null){status.setText("Only HTTPS downloads are supported.");return;}
  String name=Chats.safe(android.webkit.URLUtil.guessFileName(address,disposition,mime));
  new AlertDialog.Builder(this).setTitle("Download "+name+"?")
   .setNegativeButton("Cancel",null).setPositiveButton("Download",(dialog,which)->{
    try{
     android.app.DownloadManager.Request request=new android.app.DownloadManager.Request(Uri.parse(address))
      .setTitle(name).setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
      .setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,name);
     getSystemService(android.app.DownloadManager.class).enqueue(request);
     status.setText("Download queued.");
    }catch(RuntimeException error){status.setText("Could not start the download.");}
   }).show();
 }

 private void pickHtml(){
  Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");

  try{startActivityForResult(picker,PICK_HTML);}
  catch(RuntimeException error){Chats.toast(this,"HTML file picker unavailable");}
 }

 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==PICK_HTML&&result==RESULT_OK&&data!=null&&data.getData()!=null)readLocal(data.getData());
 }

 private void readLocal(Uri uri){
  if(!"content".equals(uri.getScheme())){status.setText("Choose an HTML document from Files.");return;}
  final int ticket=++navigation;
  ready=false;
  updateControls();
  status.setText("Opening HTML…");
  new Thread(()->{
   try(InputStream in=getContentResolver().openInputStream(uri)){
    if(in==null)throw new IOException();
    ByteArrayOutputStream output=new ByteArrayOutputStream();
    byte[] buffer=new byte[8192];
    int count;
    while((count=in.read(buffer))!=-1){
     if(output.size()+count>MAX_HTML_BYTES)throw new IOException();
     output.write(buffer,0,count);
    }
    String name=documentName(uri);
    if(!isHtmlMime(getContentResolver().getType(uri))
       &&!name.toLowerCase(java.util.Locale.ROOT).matches(".*\\.(html?|xhtml)$")
       &&!isHtmlMime(getIntent().getType()))throw new IOException("Not HTML");
    String html=new String(output.toByteArray(),StandardCharsets.UTF_8);
    runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&ticket==navigation)showLocal(name,html);});
   }catch(IOException | RuntimeException error){
    runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()&&ticket==navigation)status.setText("Choose an accessible .html, .htm or .xhtml file up to 1 MB.");});
   }
  },"Luma HTML loader").start();
 }

 private String documentName(Uri uri){
  try(android.database.Cursor cursor=getContentResolver().query(uri,
      new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))return cursor.getString(0);
  }catch(RuntimeException ignored){}
  return "HTML file";
 }

 private void showLocal(String name,String html){
  replaceViewer();
  local=true;
  ready=true;
  localName=name==null?"HTML file":name;
  if(!privatePage){lastHtml=html;lastHtmlName=localName;lastUrl=null;}
  localText=Html.fromHtml(html.replaceAll("(?is)<(script|style)\\b[^>]*>.*?</\\1\\s*>",""),
   Html.FROM_HTML_MODE_LEGACY).toString().trim();
  address.setText("");
  status.setText(localName+" · Offline preview");
  WebSettings settings=page.getSettings();
  settings.setBlockNetworkLoads(true);
  settings.setJavaScriptEnabled(false);
  String policy="<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'; img-src data:; form-action 'none'\">";
  page.loadData(android.util.Base64.encodeToString((policy+html).getBytes(StandardCharsets.UTF_8),
   android.util.Base64.NO_WRAP),"text/html","base64");
  updateControls();
 }

 private void updateControls(){
  if(usePage==null)return;
  back.setEnabled(!local&&page.canGoBack());
  forward.setEnabled(!local&&page.canGoForward());
  usePage.setEnabled(ready&&!privatePage);
  savePage.setEnabled(ready&&!privatePage);
  library.setEnabled(!privatePage);
 }

 private void capture(boolean save){
  if(!ready||privatePage)return;
  if(local){handleText(save,localName,"",localText);return;}
  final int ticket=navigation;
  final String url=page.getUrl();
  if(url==null)return;
  final String source=Uri.parse(url).getHost();
  final String pageTitle=page.getTitle();
  final int limit=save?ReadingList.MAX_TEXT:MAX_EXCERPT;
  page.evaluateJavascript("(function(){var s=window.getSelection().toString().trim();"
   +"return (s||(document.body?document.body.innerText:'')).trim().slice(0,"+(limit+1)+");})()",value->{
   if(isFinishing()||isDestroyed()||ticket!=navigation||!java.util.Objects.equals(url,page.getUrl()))return;
   try{
    Object decoded=new JSONTokener(value).nextValue();
    if(decoded instanceof String){
     handleText(save,save&&pageTitle!=null?pageTitle:source,url,(String)decoded);
     return;
    }
   }catch(Exception ignored){}
   status.setText("No page text available.");
  });
 }

 private void handleText(boolean save,String title,String url,String text){
  if(text.trim().isEmpty()){status.setText("No page text available.");return;}
  if(save)readingList.confirmSave(title,url,text);
  else review(title,text);
 }

 void review(String source,String text){
  String excerpt=text.trim();
  if(excerpt.isEmpty()){status.setText("No page text available.");return;}
  if(excerpt.length()>MAX_EXCERPT)excerpt=excerpt.substring(0,MAX_EXCERPT)+"…";
  final String selected=excerpt;
  new AlertDialog.Builder(this).setTitle("Use excerpt in Luma")
   .setMessage(selected).setNegativeButton("Cancel",null)
   .setNeutralButton("Copy",(dialog,which)->NativeUi.copy(this,"Luma page excerpt",selected))
   .setPositiveButton("Add to chat draft",(dialog,which)->addDraft(source,selected)).show();
 }

 void reviewComparison(String prompt){
  new AlertDialog.Builder(this).setTitle("Review comparison draft").setMessage(prompt)
   .setNegativeButton("Cancel",null)
   .setNeutralButton("Copy",(dialog,which)->NativeUi.copy(this,"Luma comparison draft",prompt))
   .setPositiveButton("Add to chat draft",(dialog,which)->putDraft(prompt,false)).show();
 }

 private void addDraft(String source,String excerpt){
  putDraft("Page excerpt from "+Chats.clip(source,120)+":\n"+excerpt,true);
 }

 private void putDraft(String context,boolean needsQuestion){
  sendDraft(this,context,needsQuestion);
 }

 static void sendDraft(Activity source,String context,boolean needsQuestion){
  MainActivity main=chatHost.get();
  if(main!=null&&!main.isFinishing()&&!main.isDestroyed()&&main.live!=null){
   if(!appendDraft(main,context,needsQuestion))return;
   if(main.live.pages!=null)main.live.pages.select(true);
  }else{
   pendingDraft=context;
   pendingNeedsQuestion=needsQuestion;
  }
  source.startActivity(new Intent(source,MainActivity.class)
   .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
  source.finish();
 }

 private static boolean appendDraft(MainActivity main,String context,boolean needsQuestion){
  String existing=main.input.getText().toString();
  String combined=existing.isEmpty()?context+(needsQuestion?"\n\nMy question: ":""):existing+"\n\n"+context;
  if(combined.length()>1600){
   Chats.toast(main,"Shorten the chat draft or copy the excerpt");
   return false;
  }
  main.input.setText(combined);
  main.input.setSelection(combined.length());
  return true;
 }

 @Override protected void onSaveInstanceState(Bundle state){
  super.onSaveInstanceState(state);
  if(!local&&!privatePage&&https(page.getUrl()==null?"":page.getUrl())!=null)state.putString("url",page.getUrl());
 }

 @Override public void onBackPressed(){
  if(!local&&page.canGoBack())page.goBack();
  else finish();
 }

 @Override protected void onDestroy(){
  if(page!=null){root.removeView(page);page.stopLoading();page.destroy();}
  super.onDestroy();
 }
}
