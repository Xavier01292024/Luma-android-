package app.a17.assistant;

import android.content.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

final class NativeUi {
 static LinearLayout column(Context context){
  LinearLayout box=new LinearLayout(context);
  box.setOrientation(LinearLayout.VERTICAL);
  return box;
 }
 static int dp(View view,int units){return Chats.dp(view,units);}
 static GradientDrawable fill(View view,int color,int radius){
  GradientDrawable background=new GradientDrawable();
  background.setColor(color);
  background.setCornerRadius(dp(view,radius));
  return background;
 }
 static TextView text(LinearLayout box,String copy,int size,int color){
  TextView text=new TextView(box.getContext());
  text.setText(copy);text.setTextSize(size);text.setTextColor(color);
  text.setPadding(0,dp(text,5),0,dp(text,6));
  box.addView(text,new LinearLayout.LayoutParams(-1,-2));
  return text;
 }
 static TextView note(LinearLayout box,String copy){return text(box,copy,14,0xffb1c1ba);}
 static void heading(LinearLayout box,String name){text(box,name,20,0xffedf6f0).setTypeface(null,Typeface.BOLD);}
 static LinearLayout card(LinearLayout parent,String name){
  LinearLayout card=column(parent.getContext());
  card.setBackground(fill(card,0xff202b28,20));
  int pad=dp(card,13);card.setPadding(pad,pad,pad,pad);
  LinearLayout.LayoutParams place=new LinearLayout.LayoutParams(-1,-2);
  place.bottomMargin=dp(card,10);
  parent.addView(card,place);
  if(!name.isEmpty())heading(card,name);
  return card;
 }
 static Button button(LinearLayout box,String title,Runnable action){
  Button b=Chats.button(box.getContext(),title,v->action.run());
  if(box.getOrientation()==LinearLayout.HORIZONTAL)Chats.equal(box,b);else Chats.setting(box,b);
  return b;
 }
 static LinearLayout row(LinearLayout box){
  LinearLayout row=new LinearLayout(box.getContext());
  box.addView(row,new LinearLayout.LayoutParams(-1,-2));
  return row;
 }
 static LinearLayout page(android.app.Activity activity,String name,Runnable back){
  LinearLayout root=column(activity);
  int p=dp(root,12);
  root.setPadding(p,p,p,p);
  LinearLayout header=row(root);
  Button close=Chats.button(activity,"‹ Back",v->back.run());
  header.addView(close);
  TextView title=new TextView(activity);
  title.setText(name);title.setTextColor(-1);title.setTextSize(23);title.setTypeface(null,Typeface.BOLD);
  title.setPadding(p,0,0,0);header.setGravity(Gravity.CENTER_VERTICAL);
  header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  ScrollView sc=new ScrollView(activity);
  sc.setFillViewport(false);
  LinearLayout content=column(activity);
  sc.addView(content);
  root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  activity.setContentView(root);
  Chats.borders(activity.getWindow(),root,10);
  return content;
 }
 static void copy(Context ctx,String title,String copy){
  ((android.content.ClipboardManager)ctx.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText(title,copy));
  Chats.toast(ctx,"Copied");
 }
}
