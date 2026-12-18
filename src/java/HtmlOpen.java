package app.a17.assistant;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Android entry point for a document the user opens or shares with Luma. */
public final class HtmlOpen extends Activity {
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  if(state!=null){finish();return;}
  Intent incoming=getIntent();
  String action=incoming.getAction();
  Uri document=null;
  if(Intent.ACTION_VIEW.equals(action))document=incoming.getData();
  else if(Intent.ACTION_SEND.equals(action)){
   Object stream=incoming.getParcelableExtra(Intent.EXTRA_STREAM);
   if(stream instanceof Uri)document=(Uri)stream;
   else if(incoming.getClipData()!=null&&incoming.getClipData().getItemCount()==1)
    document=incoming.getClipData().getItemAt(0).getUri();
  }
  if(document==null||!"content".equals(document.getScheme())||!LumaBrowser.isHtmlMime(incoming.getType())){
   Chats.toast(this,"Choose an HTML document from Files");
   finish();
   return;
  }
  Intent preview=new Intent(this,LumaBrowser.class).setDataAndType(document,incoming.getType())
   .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  preview.setClipData(ClipData.newRawUri("HTML document",document));
  try{startActivity(preview);}
  catch(RuntimeException error){Chats.toast(this,"Luma could not access this HTML file");}
  finish();
 }
}
