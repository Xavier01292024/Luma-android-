package app.a17.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.usb.*;
import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OtgPage extends Activity {
 private static final String QUALCOMM="qualcomm_diagnostics";
 private static final String PERMISSION="app.luma.buddy.zen.OTG_PERMISSION";
 private static final String[] FIELDS={"product","version-bootloader","unlocked","secure","is-userspace","battery-voltage"};
 private final ExecutorService io=Executors.newSingleThreadExecutor();
 private UsbManager usb;
 private LinearLayout devices;
 private TextView result,recommendation;
 private String observation="USB has not been checked yet.";
 private int requested=-1;
 private int connectionGeneration;
 private boolean running,qualcomm;

 static void open(Context context){launch(context,false);}
 static void openQualcomm(Context context){launch(context,true);}
 private static void launch(Context context,boolean qualcomm){
  Intent launch=new Intent(context,OtgPage.class).putExtra(QUALCOMM,qualcomm);
  if(!(context instanceof Activity))launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
  context.startActivity(launch);
 }

 private final BroadcastReceiver events=new BroadcastReceiver(){
  @Override public void onReceive(Context context,Intent intent){
   if(PERMISSION.equals(intent.getAction())){
    UsbDevice device=intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);
    if(device==null||device.getDeviceId()!=requested)return;
    requested=-1;
    if(usb.hasPermission(device))read(device);
    else result.setText("Android did not grant access to this USB device.");
   }else{
    if(UsbManager.ACTION_USB_DEVICE_DETACHED.equals(intent.getAction())){
     connectionGeneration++;
     result.setText("A USB device disconnected. Reconnect it and check again.");
    }
    refresh();
   }
  }
 };

 @Override protected void onCreate(Bundle state){
  super.onCreate(state);
  usb=getSystemService(UsbManager.class);
  qualcomm=getIntent().getBooleanExtra(QUALCOMM,false);
  LinearLayout page=NativeUi.page(this,qualcomm?"Qualcomm USB diagnostics":"USB / OTG",this::finish);
  if(qualcomm){
   LinearLayout guide=NativeUi.card(page,"Connection tools");
   NativeUi.note(guide,"Identify the USB mode before choosing Fastboot, authorized Android ADB, or Motorola support.");
   NativeUi.button(guide,"Motorola support",()->LumaBrowser.open(this,"https://support.motorola.com/"));
   NativeUi.button(guide,"Qualcomm developer documentation",()->LumaBrowser.open(this,"https://www.qualcomm.com/developer"));
  }
  LinearLayout connect=NativeUi.card(page,"Connect a phone");
  NativeUi.note(connect,"Connect the Moto to this phone with a USB OTG adapter and a data cable.");
  NativeUi.button(connect,"Start USB connection",this::startConnection);
  recommendation=NativeUi.note(connect,"Checking USB devices…");
  recommendation.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
  LinearLayout readout=NativeUi.card(page,"Device status");
  result=NativeUi.note(readout,"Fastboot results will appear here.");
  result.setTextIsSelectable(true);
  result.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
  NativeUi.button(readout,"Copy Fastboot results",()->NativeUi.copy(this,"Fastboot results",result.getText().toString()));
  devices=NativeUi.column(this);page.addView(devices);
  LinearLayout guide=NativeUi.card(page,"Connection options");
  NativeUi.note(guide,"Fastboot reads bootloader status. Android debugging (ADB) requires Android to be running and USB debugging to be authorized on the Moto.");
  NativeUi.button(guide,"Open Termux diagnostics",()->TermuxPage.open(this,""));
  NativeUi.note(guide,"For a recovery update over USB, open Termux diagnostics and choose USB sideload.");
  NativeUi.note(guide,"If you forgot the screen passcode, check account access and backups before considering a reset.");
  NativeUi.button(guide,"Locked Moto help",this::showRecoveryHelp);
  NativeUi.note(guide,"Add a question about your connection. You can edit the detected status before sending it to Luma.");
  NativeUi.button(guide,"+ Add prompt",()->IssueResearch.open(this,"USB OTG observation: "+observation+"\nFastboot status: "+result.getText()+"\n\nMy question: "));
  if(!qualcomm){
   NativeUi.note(guide,"Moto G Power 5G (2024) uses MediaTek Dimensity 7020.");
   NativeUi.note(guide,"The photographed XT2417-1 / fogo is a separate moto g 5G (2024) model. Read its Fastboot product before choosing device-specific files.");
   NativeUi.note(guide,"This page supports standard Fastboot over USB. Use the product and bootloader results to identify the connected device.");
   NativeUi.note(guide,"Read Fastboot status reports supported product, bootloader, lock, mode, and battery fields. Some devices do not provide every field. Match the exact product before choosing firmware.");
   NativeUi.button(guide,"Motorola Software Fix information",()->LumaBrowser.open(this,"https://en-us.support.motorola.com/app/answers/detail/a_id/167770"));
   NativeUi.button(guide,"Qualcomm USB diagnostics",()->openQualcomm(this));
  }
  IntentFilter filter=new IntentFilter(PERMISSION);
  filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
  filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
  if(Build.VERSION.SDK_INT>=33)registerReceiver(events,filter,Context.RECEIVER_NOT_EXPORTED);
  else registerReceiver(events,filter);
 }

 @Override protected void onResume(){super.onResume();refresh();}

 private void refresh(){scan(false);}

 private void startConnection(){
  if(running||requested!=-1){Chats.toast(this,"A USB check is already active");return;}
  result.setText("USB check complete. See the recommended step.");
  scan(true);
 }

 private void showRecoveryHelp(){
  new AlertDialog.Builder(this).setTitle("Locked Moto help")
   .setMessage("USB diagnostics can identify the phone’s mode. Access to files requires unlocking the Moto. If the passcode is forgotten, first check available backups and make sure you can sign in to the Google Account previously used on the Moto. An official factory reset erases local data and may ask for that Google Account during setup.")
   .setNegativeButton("Close",null)
   .setNeutralButton("Google account help",(dialog,which)->LumaBrowser.open(this,"https://support.google.com/accounts/answer/7682439"))
   .setPositiveButton("Motorola support",(dialog,which)->LumaBrowser.open(this,"https://support.motorola.com/")).show();
 }

 private void recommend(String detected,String next){
  observation=detected;
  recommendation.setText(detected+"\n"+next);
 }

 private void scan(boolean start){
  devices.removeAllViews();
  if(usb==null||!getPackageManager().hasSystemFeature("android.hardware.usb.host")){
   recommend("USB host mode is unavailable.","Try a computer with Android Platform Tools.");
   return;
  }
  Map<String,UsbDevice> devicesNow=usb.getDeviceList();
  if(requested!=-1){
   boolean stillConnected=false;
   for(UsbDevice device:devicesNow.values())if(device.getDeviceId()==requested)stillConnected=true;
   if(!stillConnected)requested=-1;
  }
  if(devicesNow.isEmpty()){
   recommend("No USB device detected.","Reconnect the OTG adapter and try a data-capable cable. Then tap Start USB connection.");
   return;
  }
  if(devicesNow.size()>1)
   recommend("Multiple USB devices detected.","Use the action under the Moto’s entry below.");
  for(UsbDevice device:devicesNow.values()){
   String label=device.getProductName();
   LinearLayout item=NativeUi.card(devices,label==null?"USB device":label);
   String ids=String.format(Locale.ROOT,"USB %04x:%04x",device.getVendorId(),device.getProductId());
   NativeUi.note(item,ids);
   if(device.getVendorId()==0x0e8d)
    NativeUi.note(item,"MediaTek USB vendor ID. Check the interface below to identify its current mode.");
   int mode=usbMode(device.getVendorId(),device.getProductId(),find(device,3)!=null,find(device,1)!=null);
   String report=descriptorReport(device,mode);
   NativeUi.note(item,modeLabel(mode));
   if(devicesNow.size()==1)recommend(modeLabel(mode),nextStep(mode));
   NativeUi.button(item,"Copy USB report",()->NativeUi.copy(this,"Luma USB report",report));
   if(mode==3){
    NativeUi.note(item,"Use the manufacturer’s recovery support for this mode.");
   }else if(mode==2){
    NativeUi.button(item,"Read Fastboot status",()->permit(device));
   }else if(mode==1){
    NativeUi.note(item,"ADB requires approval on the connected phone.");
    NativeUi.button(item,"Open Termux diagnostics",()->TermuxPage.open(this,""));
   }else if(mode==4){
    NativeUi.note(item,"This USB ID identifies the vendor. It does not establish what protocol the device supports.");
   }else NativeUi.note(item,"The Android interface list does not identify a standard debugging mode.");
   if(start&&devicesNow.size()==1&&mode==2)permit(device);
  }
 }

 private static String nextStep(int mode){
  switch(mode){
   case 2:return "Read Fastboot status and approve USB access on this phone if prompted.";
   case 1:return "Use Termux diagnostics if debugging was already authorized. If you forgot the screen passcode, open Locked Moto help.";
   case 3:return "Contact the phone manufacturer for recovery help.";
   default:return "Check the cable and the Moto’s screen. If you forgot the passcode, open Locked Moto help.";
  }
 }

 static int usbMode(int vendor,int product,boolean fastboot,boolean adb){
  if(vendor==0x05c6&&product==0x9008)return 3;
  if(fastboot)return 2;
  if(adb)return 1;
  return vendor==0x05c6?4:0;
 }

 private static String modeLabel(int mode){
  switch(mode){
   case 3:return "Qualcomm emergency download device detected (9008)";
   case 2:return "Fastboot interface detected";
   case 1:return "Android debugging interface detected";
   case 4:return "Qualcomm USB device · mode unknown";
   default:return "Standard ADB or Fastboot interface not detected";
  }
 }

 private static String descriptorReport(UsbDevice device,int mode){
  StringBuilder report=new StringBuilder(String.format(Locale.ROOT,
   "USB %04x:%04x\n%s\nDevice class %02x/%02x/%02x",
   device.getVendorId(),device.getProductId(),modeLabel(mode),
   device.getDeviceClass(),device.getDeviceSubclass(),device.getDeviceProtocol()));
  for(int i=0;i<device.getInterfaceCount();i++){
   UsbInterface iface=device.getInterface(i);
   report.append(String.format(Locale.ROOT,"\nInterface %d · %02x/%02x/%02x · %d endpoints",
    iface.getId(),iface.getInterfaceClass(),iface.getInterfaceSubclass(),
    iface.getInterfaceProtocol(),iface.getEndpointCount()));
  }
  return report.toString();
 }

 private static UsbInterface find(UsbDevice device,int protocol){
  for(int i=0;i<device.getInterfaceCount();i++){
   UsbInterface candidate=device.getInterface(i);
   if(candidate.getInterfaceClass()==UsbConstants.USB_CLASS_VENDOR_SPEC
    &&candidate.getInterfaceSubclass()==0x42&&candidate.getInterfaceProtocol()==protocol
    &&endpoint(candidate,UsbConstants.USB_DIR_IN)!=null
    &&endpoint(candidate,UsbConstants.USB_DIR_OUT)!=null)return candidate;
  }
  return null;
 }

 private static UsbEndpoint endpoint(UsbInterface candidate,int direction){
  for(int i=0;i<candidate.getEndpointCount();i++){
   UsbEndpoint ep=candidate.getEndpoint(i);
   if(ep.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK&&ep.getDirection()==direction)return ep;
  }
  return null;
 }

 private void permit(UsbDevice device){
  if(usbMode(device.getVendorId(),device.getProductId(),find(device,3)!=null,false)!=2)return;
  if(running||requested!=-1){Chats.toast(this,"A USB request is already active");return;}
  if(usb.hasPermission(device)){read(device);return;}
  requested=device.getDeviceId();
  result.setText("Waiting for USB permission on this phone…");
  Intent action=new Intent(PERMISSION).setPackage(getPackageName());
  int flags=PendingIntent.FLAG_UPDATE_CURRENT;
  if(Build.VERSION.SDK_INT>=31)flags|=PendingIntent.FLAG_MUTABLE;
  try{usb.requestPermission(device,PendingIntent.getBroadcast(this,requested,action,flags));}
  catch(RuntimeException unavailable){
   requested=-1;result.setText("Could not request USB access. Reconnect the Moto and try again.");
  }
 }

 private void read(UsbDevice device){
  if(running)return;
  running=true;
  final int generation=connectionGeneration;
  result.setText("Reading Fastboot status…");
  io.execute(()->{
   String status;
   try{status=readDevice(device);}
   catch(IOException | RuntimeException failure){status=failure.getMessage();}
   String reply=status==null?"Could not read the Moto. Check its USB mode.":status;
   runOnUiThread(()->{running=false;if(!isDestroyed()&&!isFinishing()&&generation==connectionGeneration)result.setText(reply);});
  });
 }

 private String readDevice(UsbDevice device)throws IOException{
  UsbInterface iface=find(device,3);
  if(iface==null)throw new IOException("Fastboot interface unavailable.");
  UsbDeviceConnection connection=usb.openDevice(device);
  if(connection==null)throw new IOException("USB permission or device connection was lost.");
  try{
   if(!connection.claimInterface(iface,false))throw new IOException("Could not claim the Fastboot interface. Close other USB tools first.");
   try{
    UsbEndpoint in=endpoint(iface,UsbConstants.USB_DIR_IN);
    UsbEndpoint out=endpoint(iface,UsbConstants.USB_DIR_OUT);
    StringBuilder lines=new StringBuilder();
    for(String field:FIELDS){
     if(Thread.currentThread().isInterrupted())throw new IOException("USB query canceled.");
     lines.append(field).append(": ").append(query(connection,in,out,field)).append('\n');
    }
    return lines.toString().trim();
   }finally{connection.releaseInterface(iface);}
  }finally{connection.close();}
 }

 private static String query(UsbDeviceConnection link,UsbEndpoint in,UsbEndpoint out,String field)throws IOException{
  byte[] command=("getvar:"+field).getBytes(StandardCharsets.US_ASCII);
  if(link.bulkTransfer(out,command,command.length,1500)!=command.length)
   throw new IOException("The Moto did not accept a Fastboot query. Reconnect it and try again.");
  byte[] reply=new byte[256];
  for(int i=0;i<6;i++){
   int length=link.bulkTransfer(in,reply,reply.length,1500);
   if(length<4)throw new IOException("The Moto did not return a Fastboot response.");
   String type=new String(reply,0,4,StandardCharsets.US_ASCII);
   String value=new String(reply,4,length-4,StandardCharsets.UTF_8).replaceAll("[\\p{Cntrl}]","").trim();
   if("OKAY".equals(type))return value.isEmpty()?"not reported":value;
   if("FAIL".equals(type))return value.isEmpty()?"unavailable":"unavailable ("+value+")";
   if(!"INFO".equals(type)&&!"TEXT".equals(type))throw new IOException("Unexpected Fastboot response.");
  }
  throw new IOException("Fastboot returned too many status packets.");
 }

 @Override protected void onDestroy(){
  unregisterReceiver(events);
  io.shutdownNow();
  super.onDestroy();
 }
}
