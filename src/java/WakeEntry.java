package app.a17.assistant;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public final class WakeEntry extends Activity {
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  String draft=getIntent().getStringExtra("draft");
  if(draft!=null&&!draft.isEmpty()){
   LumaBrowser.sendDraft(this,draft,false);
  }else{
   startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
  }
  finish();
 }
}
