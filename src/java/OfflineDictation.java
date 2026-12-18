package app.a17.assistant;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

final class OfflineDictation {
 interface Listener {
  void onWords(String words);
  void onStatus(String message,boolean listening);
 }

 private final Context activity;
 private final Listener listener;
 private SpeechRecognizer session;
 private int generation;

 OfflineDictation(Context activity,Listener listener){
  this.activity=activity;
  this.listener=listener;
 }

 static boolean available(Context activity){
  try{return Build.VERSION.SDK_INT>=31&&SpeechRecognizer.isOnDeviceRecognitionAvailable(activity);}
  catch(RuntimeException unavailable){return false;}
 }

 boolean listening(){return session!=null;}

 void start(){
  stop();
  if(!available(activity)){
   listener.onStatus("On-device speech is unavailable. Check Android’s speech service and language packs.",false);
   return;
  }
  int ticket=++generation;
  try{
   session=SpeechRecognizer.createOnDeviceSpeechRecognizer(activity);
   session.setRecognitionListener(new RecognitionListener(){
    @Override public void onReadyForSpeech(Bundle params){if(ticket==generation)listener.onStatus("Listening offline…",true);}
    @Override public void onBeginningOfSpeech(){}
    @Override public void onRmsChanged(float rms){}
    @Override public void onBufferReceived(byte[] buffer){}
    @Override public void onEndOfSpeech(){if(ticket==generation)listener.onStatus("Transcribing…",true);}
    @Override public void onPartialResults(Bundle results){}
    @Override public void onEvent(int event,Bundle data){}
    @Override public void onError(int error){
     if(ticket!=generation)return;
     stop();
     listener.onStatus(error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT
      ?"No speech heard. Try again.":"On-device speech could not finish. Check microphone access and the offline language pack.",false);
    }
    @Override public void onResults(Bundle results){
     if(ticket!=generation)return;
     ArrayList<String> words=results==null?null:results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
     stop();
     if(words==null||words.isEmpty()||words.get(0)==null||words.get(0).trim().isEmpty()){
      listener.onStatus("No speech heard. Try again.",false);return;
     }
     listener.onStatus("Transcribed offline",false);
     listener.onWords(words.get(0).trim());
    }
   });
   Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
   listener.onStatus("Starting microphone…",true);
   session.startListening(request);
  }catch(RuntimeException failure){
   stop();
   listener.onStatus("Could not start on-device speech.",false);
  }
 }

 void stop(){
  generation++;
  SpeechRecognizer old=session;
  session=null;
  if(old!=null){
   try{old.cancel();}catch(RuntimeException ignored){}
   try{old.destroy();}catch(RuntimeException ignored){}
  }
 }
}
