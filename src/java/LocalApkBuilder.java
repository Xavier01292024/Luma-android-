package app.a17.assistant;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import com.android.apksig.ApkSigner;
import com.android.tools.r8.D8;
import com.android.tools.r8.D8Command;
import com.android.tools.r8.OutputMode;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class LocalApkBuilder {
 static final String ENTRY="app/src/main/java/local/luma/starter/MainActivity.java";
 private static final String PACKAGE_TEMPLATE="local.luma.generated.a0000000000000000";
 private static final String KEY_ALIAS="luma_local_app_signing";

 static byte[] build(Context context,File api,byte[] classes,String project)throws Exception{
  if(!hasActivity(classes))throw new IOException("The project must compile local.luma.starter.MainActivity.");
  File directory=Files.createTempDirectory(context.getCacheDir().toPath(),"apk-").toFile();
  try{
   File jar=new File(directory,"classes.jar");
   File dex=new File(directory,"dex.zip");
   File unsigned=new File(directory,"unsigned.apk");
   File signed=new File(directory,"signed.apk");
   Files.write(jar.toPath(),classes);
   D8.run(D8Command.builder().addProgramFiles(jar.toPath()).addLibraryFiles(api.toPath())
    .setMinApiLevel(29).setOutput(dex.toPath(),OutputMode.DexIndexed).build());
   Chats.check();
   byte[] manifest;
   try(InputStream data=context.getAssets().open("luma-generated-manifest.axml")){
    ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    copy(data,bytes);
    manifest=bytes.toByteArray();
   }
   String suffix=String.format(java.util.Locale.ROOT,"%016x",java.nio.ByteBuffer.wrap(
    MessageDigest.getInstance("SHA-256").digest(project.getBytes(StandardCharsets.UTF_8))).getLong());
   replacePackage(manifest,"local.luma.generated.a"+suffix);
   try(ZipFile input=new ZipFile(dex);ZipOutputStream apk=new ZipOutputStream(new FileOutputStream(unsigned))){
    apk.putNextEntry(new ZipEntry("AndroidManifest.xml"));
    apk.write(manifest);
    apk.closeEntry();
    apk.putNextEntry(new ZipEntry("classes.dex"));
    try(InputStream contents=input.getInputStream(input.getEntry("classes.dex"))){copy(contents,apk);}
    apk.closeEntry();
   }
   sign(unsigned,signed);
   return Files.readAllBytes(signed.toPath());
  }finally{
   File[] entries=directory.listFiles();
   if(entries!=null)for(File file:entries)file.delete();
   directory.delete();
  }
 }

 private static boolean hasActivity(byte[] classes)throws IOException{
  try(ZipInputStream input=new ZipInputStream(new ByteArrayInputStream(classes))){
   ZipEntry entry;
   while((entry=input.getNextEntry())!=null)
    if("local/luma/starter/MainActivity.class".equals(entry.getName()))return true;
   return false;
  }
 }

 private static void copy(InputStream from,OutputStream to)throws IOException{
  byte[] buffer=new byte[8192];
  int count;
  while((count=from.read(buffer))!=-1)to.write(buffer,0,count);
 }

 static void replacePackage(byte[] manifest,String applicationId)throws IOException{
  byte[] oldName=PACKAGE_TEMPLATE.getBytes(StandardCharsets.UTF_16LE);
  byte[] newName=applicationId.getBytes(StandardCharsets.UTF_16LE);
  if(newName.length!=oldName.length)throw new IOException("Invalid APK package identifier");
  int offset=-1;
  for(int i=0;i<=manifest.length-oldName.length;i++){
   int matched=0;
   while(matched<oldName.length&&manifest[i+matched]==oldName[matched])matched++;
   if(matched==oldName.length){offset=i;break;}
  }
  if(offset<0)throw new IOException("APK manifest template is missing its package identifier");
  System.arraycopy(newName,0,manifest,offset,newName.length);
 }

 private static synchronized void sign(File input,File output)throws Exception{
  KeyStore store=KeyStore.getInstance("AndroidKeyStore");
  store.load(null);
  if(!store.containsAlias(KEY_ALIAS)){
   KeyPairGenerator keys=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA,"AndroidKeyStore");
   keys.initialize(new KeyGenParameterSpec.Builder(KEY_ALIAS,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
    .setKeySize(2048).setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA512)
    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1,KeyProperties.SIGNATURE_PADDING_RSA_PSS)
    .build());
   keys.generateKeyPair();
  }
  KeyStore.PrivateKeyEntry entry=(KeyStore.PrivateKeyEntry)store.getEntry(KEY_ALIAS,null);
  ApkSigner.SignerConfig signer=new ApkSigner.SignerConfig.Builder("Luma",entry.getPrivateKey(),
    Collections.singletonList((X509Certificate)entry.getCertificate())).build();
  new ApkSigner.Builder(Collections.singletonList(signer)).setInputApk(input).setOutputApk(output)
   .setMinSdkVersion(29).setV1SigningEnabled(false).setV2SigningEnabled(true).setV3SigningEnabled(false).build().sign();
 }
}
