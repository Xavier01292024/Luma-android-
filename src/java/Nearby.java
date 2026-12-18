package app.a17.assistant;

import android.app.*;
import android.content.*;
import android.net.nsd.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.util.*;

final class Nearby {
 private static final String TYPE="_luma._tcp.";
 private final Activity activity;
 private final NsdManager mdns;
 private final Set<String> peers=new TreeSet<String>();
 private final TextView status;
 private volatile ServerSocket server;
 private boolean advertising, browsing, closed;
 private String ownName="Luma", detail="Starting discovery…";

 static void show(Activity activity) {
  new Nearby(activity).open();
 }
 private Nearby(Activity owner) {
  activity=owner;
  mdns=(NsdManager)activity.getSystemService(Context.NSD_SERVICE);
  status=new TextView(activity);
  int p=Chats.dp(status,18);
  status.setPadding(p,p,p,p);
 }
 private void open() {
  AlertDialog dialog=new AlertDialog.Builder(activity).setTitle("Nearby Luma")
      .setMessage("Visible on the same Wi-Fi while this panel is open. Nearby devices see only the service name.")
      .setView(status).setNegativeButton("Stop & close",null).create();
  dialog.setOnDismissListener(d -> stop());
  dialog.show();
  try {
   server=new ServerSocket(0);
   Thread thread=new Thread(this::serve,"Luma discovery");
   thread.setDaemon(true);
   thread.start();
   NsdServiceInfo info=new NsdServiceInfo();
   info.setServiceName(ownName);
   info.setServiceType(TYPE);
   info.setPort(server.getLocalPort());
   mdns.registerService(info,NsdManager.PROTOCOL_DNS_SD,registration);
   advertising=true;
   mdns.discoverServices(TYPE,NsdManager.PROTOCOL_DNS_SD,discovery);
   browsing=true;
  } catch(Exception e) {
   stop();
   status.setText("Nearby discovery unavailable on this network.");
  }
 }
 private void serve() {
  ServerSocket listener=server;
  try {
   while(!listener.isClosed()) {
    try(Socket peer=listener.accept()) {
     peer.getOutputStream().write("Luma discovery\n".getBytes("UTF-8"));
    }
   }
  } catch(IOException ignored) {}
 }
 private void stop() {
  closed=true;
  if(browsing)try{mdns.stopServiceDiscovery(discovery);}catch(RuntimeException ignored){}
  if(advertising)try{mdns.unregisterService(registration);}catch(RuntimeException ignored){}
  ServerSocket listener=server;
  if(listener!=null)try{listener.close();}catch(IOException ignored){}
 }
 private void update() {
  if(closed)return;
  StringBuilder text=new StringBuilder(detail);
  for(String name:peers)if(!ownName.equals(name))text.append("\n").append(name);
  status.setText(text);
 }
 private final NsdManager.RegistrationListener registration=new NsdManager.RegistrationListener(){
  public void onServiceRegistered(NsdServiceInfo info){activity.runOnUiThread(()->{ownName=info.getServiceName();detail="Visible as "+ownName;update();});}
  public void onRegistrationFailed(NsdServiceInfo info,int code){activity.runOnUiThread(()->{detail="Could not advertise on Wi-Fi ("+code+")";update();});}
  public void onUnregistrationFailed(NsdServiceInfo info,int code){}
  public void onServiceUnregistered(NsdServiceInfo info){}
 };
 private final NsdManager.DiscoveryListener discovery=new NsdManager.DiscoveryListener(){
  public void onDiscoveryStarted(String type){}
  public void onDiscoveryStopped(String type){}
  public void onStopDiscoveryFailed(String type,int code){}
  public void onStartDiscoveryFailed(String type,int code){activity.runOnUiThread(()->{detail+="\nScan unavailable ("+code+")";update();});}
  public void onServiceFound(NsdServiceInfo info){activity.runOnUiThread(()->{peers.add(info.getServiceName());update();});}
  public void onServiceLost(NsdServiceInfo info){activity.runOnUiThread(()->{peers.remove(info.getServiceName());update();});}
 };
}
