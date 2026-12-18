package app.a17.assistant;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ViewGroup;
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

final class ReadingList {
 static final int MAX_TEXT=12000;
 private static final int MAX_ITEMS=100;
 private final LumaBrowser browser;
 private final SharedPreferences storage;

 ReadingList(LumaBrowser browser){
  this.browser=browser;
  storage=browser.getSharedPreferences("browser_reading_list",Context.MODE_PRIVATE);
 }

 void confirmSave(String title,String url,String text){
  boolean clipped=text.length()>MAX_TEXT;
  String snapshot=clipped?text.substring(0,MAX_TEXT):text;
  String name=title.trim().isEmpty()?"Saved page":Chats.clip(title.trim(),120);
  new AlertDialog.Builder(browser).setTitle("Save to reading list?")
   .setMessage(name+"\n\n"+(clipped?"Save the first 12,000 characters for offline reading.":"Save the text for offline reading."))
   .setNegativeButton("Cancel",null)
   .setPositiveButton("Save",(dialog,which)->save(name,url,snapshot)).show();
 }

 private void save(String title,String url,String text){
  ArrayList<Entry> entries=load();
  String existing=null;
  for(Entry entry:entries){
   if(url.isEmpty()?entry.url.isEmpty()&&entry.title.equals(title)&&entry.text.equals(text):url.equals(entry.url)){
    existing=entry.id;
    break;
   }
  }
  if(existing==null&&storage.getAll().size()>=MAX_ITEMS){
   Chats.toast(browser,"Reading list is full. Remove a saved page first.");
   return;
  }
  try{
   JSONObject record=new JSONObject().put("title",title).put("url",url).put("text",text)
    .put("savedAt",System.currentTimeMillis());
   storage.edit().putString(existing==null?UUID.randomUUID().toString():existing,record.toString()).apply();
   Chats.toast(browser,existing==null?"Saved for offline reading":"Saved page updated");
  }catch(JSONException failure){Chats.toast(browser,"Could not save this page");}
 }

 private ArrayList<Entry> load(){
  ArrayList<Entry> entries=new ArrayList<>();
  for(Map.Entry<String,?> value:storage.getAll().entrySet()){
   if(!(value.getValue() instanceof String))continue;
   try{entries.add(new Entry(value.getKey(),new JSONObject((String)value.getValue())));}
   catch(JSONException invalid){android.util.Log.w("LumaReadingList","Invalid saved page");}
  }
  entries.sort(Comparator.comparingLong((Entry entry)->entry.savedAt).reversed());
  return entries;
 }

 private static final class Entry {
  final String id,title,url,text;
  final long savedAt;
  Entry(String id,JSONObject record)throws JSONException{
   this.id=id;
   title=record.getString("title");
   url=record.getString("url");
   text=record.getString("text");
   savedAt=record.getLong("savedAt");
  }
 }

 void open(){
  LinearLayout content=NativeUi.column(browser);
  int pad=NativeUi.dp(content,16);
  content.setPadding(pad,0,pad,pad);
  EditText search=new EditText(browser);
  search.setHint("Search saved pages");
  search.setSingleLine(true);
  content.addView(search);
  TextView status=new TextView(browser);
  content.addView(status);
  ListView list=new ListView(browser);
  content.addView(list,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,NativeUi.dp(content,240)));
  ArrayAdapter<String> rows=new ArrayAdapter<>(browser,android.R.layout.simple_list_item_1);
  list.setAdapter(rows);
  ArrayList<Entry> entries=load();
  ArrayList<Entry> matches=new ArrayList<>();
  Runnable filter=()->{
   String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
   matches.clear();
   ArrayList<String> titles=new ArrayList<>();
   for(Entry entry:entries){
    if(!entry.title.toLowerCase(Locale.ROOT).contains(query)
       &&!entry.text.toLowerCase(Locale.ROOT).contains(query)
       &&!entry.url.toLowerCase(Locale.ROOT).contains(query))continue;
    matches.add(entry);
    titles.add(entry.title);
   }
   rows.setNotifyOnChange(false);
   rows.clear();
   rows.addAll(titles);
   rows.notifyDataSetChanged();
   status.setText(matches.isEmpty()?(entries.isEmpty()?"Save a page from Browser to read its text offline.":"No matches."):
    matches.size()+(matches.size()==1?" saved page":" saved pages"));
  };
  search.addTextChangedListener(new TextWatcher(){
   public void beforeTextChanged(CharSequence text,int start,int count,int after){}
   public void onTextChanged(CharSequence text,int start,int before,int count){filter.run();}
   public void afterTextChanged(Editable text){}
  });
  AlertDialog dialog=new AlertDialog.Builder(browser).setTitle("Reading list").setView(content)
   .setNegativeButton("Close",null).create();
  NativeUi.button(content,"Compare two saved pages",()->chooseSources(new ArrayList<>(entries)));
  list.setOnItemClickListener((parent,view,index,id)->preview(matches.get(index),dialog,entries,filter));
  filter.run();
  dialog.show();
 }

 private void chooseSources(ArrayList<Entry> entries){
  if(entries.size()<2){Chats.toast(browser,"Save two pages to compare them");return;}
  chooseSource("Choose source A",entries,first->{
   ArrayList<Entry> remaining=new ArrayList<>(entries);
   remaining.remove(first);
   chooseSource("Choose source B",remaining,second->compare(first,second));
  });
 }

 private void chooseSource(String title,ArrayList<Entry> entries,java.util.function.Consumer<Entry> choose){
  String[] labels=new String[entries.size()];
  for(int i=0;i<entries.size();i++){
   Entry entry=entries.get(i);
   String origin=entry.url.isEmpty()?"Offline HTML":android.net.Uri.parse(entry.url).getHost();
   labels[i]=entry.title+(origin==null?"":"\n"+origin);
  }
  new AlertDialog.Builder(browser).setTitle(title).setItems(labels,(dialog,index)->choose.accept(entries.get(index)))
   .setNegativeButton("Cancel",null).show();
 }

 private void compare(Entry first,Entry second){
  ScrollView scroll=new ScrollView(browser);
  LinearLayout body=NativeUi.column(browser);
  int pad=NativeUi.dp(body,16);
  body.setPadding(pad,0,pad,pad);
  scroll.addView(body);
  EditText question=field(body,"Question",160,2);
  question.setText("Where do the sources agree or disagree? What does each leave unanswered?");
  EditText excerptA=comparisonExcerpt(body,"Source A",first);
  EditText excerptB=comparisonExcerpt(body,"Source B",second);
  AlertDialog dialog=new AlertDialog.Builder(browser).setTitle("Compare sources")
   .setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Review draft",null).create();
  dialog.show();
  dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view->{
   if(question.getText().toString().trim().isEmpty()){question.setError("Enter a question");return;}
   if(excerptA.getText().toString().trim().isEmpty()){excerptA.setError("Enter an excerpt from source A");return;}
   if(excerptB.getText().toString().trim().isEmpty()){excerptB.setError("Enter an excerpt from source B");return;}
   String prompt=question.getText().toString().trim()
    +"\nUse the excerpts as reference material. Cite A or B for each claim and say when the excerpts are insufficient."
    +"\n\n[A] "+Chats.clip(first.title,80)+"\n"+excerptA.getText().toString().trim()
    +"\n\n[B] "+Chats.clip(second.title,80)+"\n"+excerptB.getText().toString().trim();
   dialog.dismiss();
   browser.reviewComparison(prompt);
  });
 }

 private EditText comparisonExcerpt(LinearLayout body,String label,Entry entry){
  TextView title=new TextView(browser);
  title.setText(label+" · "+entry.title);
  body.addView(title);
  EditText excerpt=field(body,label+" excerpt",480,4);
  excerpt.setText(Chats.clip(entry.text.trim(),460));
  return excerpt;
 }

 private EditText field(LinearLayout body,String hint,int limit,int lines){
  EditText field=new EditText(browser);
  field.setHint(hint);
  field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
  field.setMinLines(lines);
  field.setMaxLines(lines);
  field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(limit)});
  body.addView(field,new LinearLayout.LayoutParams(-1,-2));
  return field;
 }

 private void preview(Entry entry,AlertDialog library,ArrayList<Entry> entries,Runnable refresh){
  ScrollView scroll=new ScrollView(browser);
  LinearLayout body=NativeUi.column(browser);
  int pad=NativeUi.dp(body,16);
  body.setPadding(pad,0,pad,pad);
  TextView text=new TextView(browser);
  text.setText(entry.text);
  text.setTextIsSelectable(true);
  body.addView(text);
  scroll.addView(body);
  AlertDialog preview=new AlertDialog.Builder(browser).setTitle(entry.title).setView(scroll)
   .setNegativeButton("Back",null).create();
  if(!entry.url.isEmpty())NativeUi.button(body,"Reopen original page",()->{
   preview.dismiss();
   library.dismiss();
   browser.navigate(entry.url);
  });
  NativeUi.button(body,"Use text in Luma",()->{
   int start=text.getSelectionStart(),end=text.getSelectionEnd();
   String excerpt=start>=0&&end>start?entry.text.substring(start,end):entry.text;
   browser.review(entry.title,excerpt);
  });
  NativeUi.button(body,"Remove saved page",()->new AlertDialog.Builder(browser).setTitle("Remove saved page?")
   .setNegativeButton("Keep",null).setPositiveButton("Remove",(dialog,which)->{
    storage.edit().remove(entry.id).apply();
    entries.remove(entry);
    preview.dismiss();
    refresh.run();
   }).show());
  preview.show();
 }
}
