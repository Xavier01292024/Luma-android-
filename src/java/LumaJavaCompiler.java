package app.a17.assistant;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.eclipse.jdt.core.compiler.CategorizedProblem;
import org.eclipse.jdt.core.compiler.CompilationProgress;
import org.eclipse.jdt.internal.compiler.ClassFile;
import org.eclipse.jdt.internal.compiler.Compiler;
import org.eclipse.jdt.internal.compiler.DefaultErrorHandlingPolicies;
import org.eclipse.jdt.internal.compiler.batch.CompilationUnit;
import org.eclipse.jdt.internal.compiler.classfmt.ClassFileReader;
import org.eclipse.jdt.internal.compiler.classfmt.ClassFormatException;
import org.eclipse.jdt.internal.compiler.env.INameEnvironment;
import org.eclipse.jdt.internal.compiler.env.NameEnvironmentAnswer;
import org.eclipse.jdt.internal.compiler.impl.CompilerOptions;
import org.eclipse.jdt.internal.compiler.problem.DefaultProblemFactory;

final class LumaJavaCompiler {
 static final int MAX_SOURCE_CHARS=220000;
 static final int MAX_FILES=48;
 private static final int MAX_CLASS_BYTES=4*1024*1024;

 static final class Result {
  final byte[] jar;
  final String report;
  Result(byte[] jar,String report){this.jar=jar;this.report=report;}
 }

 static Result compile(File api,Map<String,String> sources,BooleanSupplier stopped)throws IOException {
  if(sources.isEmpty()||sources.size()>MAX_FILES)throw new IOException("Choose a project with 1–48 Java files");
  CompilationUnit[] units=new CompilationUnit[sources.size()];
  int index=0,total=0;
  for(Map.Entry<String,String> source:sources.entrySet()){
   if(stopped.getAsBoolean())return new Result(null,"Compilation stopped.");
   String path=source.getKey();
   if(path.startsWith("/")||path.contains("\\")||path.contains("..")||!path.endsWith(".java"))
    throw new IOException("Invalid Java source path: "+path);
   total+=source.getValue().length();
   if(total>MAX_SOURCE_CHARS)throw new IOException("The project exceeds the local source limit");
   units[index++]=new CompilationUnit(source.getValue().toCharArray(),path,"UTF-8");
  }
  StringBuilder report=new StringBuilder();
  Map<String,byte[]> classes=new LinkedHashMap<>();
  int[] counts=new int[3];
  boolean[] tooLarge={false};
  Map<String,String> flags=new HashMap<>();
  flags.put(CompilerOptions.OPTION_Source,CompilerOptions.VERSION_1_8);
  flags.put(CompilerOptions.OPTION_Compliance,CompilerOptions.VERSION_1_8);
  flags.put(CompilerOptions.OPTION_TargetPlatform,CompilerOptions.VERSION_1_8);
  flags.put(CompilerOptions.OPTION_Process_Annotations,CompilerOptions.DISABLED);
  flags.put(CompilerOptions.OPTION_LineNumberAttribute,CompilerOptions.GENERATE);
  flags.put(CompilerOptions.OPTION_SourceFileAttribute,CompilerOptions.GENERATE);
  try(SdkLibrary library=new SdkLibrary(api)){
   CompilationProgress progress=new CompilationProgress(){
    public void begin(int work){}
    public void done(){}
    public boolean isCanceled(){return stopped.getAsBoolean()||tooLarge[0];}
    public void setTaskName(String task){}
    public void worked(int completed,int remaining){}
   };
   Compiler compiler=new Compiler(library,DefaultErrorHandlingPolicies.proceedWithAllProblems(),
    new CompilerOptions(flags),result->{
     CategorizedProblem[] problems=result.getProblems();
     if(problems!=null)for(CategorizedProblem problem:problems){
      counts[problem.isError()?0:1]++;
      if(report.length()<12000){
       report.append(problem.isError()?"Error":"Warning").append(" · ")
        .append(problem.getOriginatingFileName()).append(':').append(problem.getSourceLineNumber())
        .append("\n").append(problem.getMessage()).append("\n\n");
      }
     }
     if(!result.hasErrors())for(ClassFile output:result.getClassFiles()){
      byte[] bytes=output.getBytes();
      counts[2]+=bytes.length;
      if(counts[2]>MAX_CLASS_BYTES){tooLarge[0]=true;break;}
      classes.put(new String(output.fileName())+".class",bytes);
     }
    },new DefaultProblemFactory(Locale.getDefault()),new PrintWriter(new StringWriter()),progress);
   compiler.useSingleThread=true;
   compiler.compile(units);
  }
  if(stopped.getAsBoolean())return new Result(null,"Compilation stopped.");
  if(tooLarge[0])return new Result(null,"Compiled output exceeded 4 MB.");
  String summary=counts[0]+" errors, "+counts[1]+" warnings";
  if(counts[0]>0)return new Result(null,"Compilation failed · "+summary+"\n\n"+report);
  if(classes.isEmpty())return new Result(null,"No Java classes were produced.\n\n"+report);
  ByteArrayOutputStream buffer=new ByteArrayOutputStream();
  try(ZipOutputStream zip=new ZipOutputStream(buffer)){
   for(Map.Entry<String,byte[]> entry:classes.entrySet()){
    zip.putNextEntry(new ZipEntry(entry.getKey()));
    zip.write(entry.getValue());
    zip.closeEntry();
   }
  }
  return new Result(buffer.toByteArray(),"Compiled "+classes.size()+" class files · "+summary+"\n\n"+report);
 }

 private static final class SdkLibrary implements INameEnvironment,AutoCloseable {
  private final ZipFile archive;
  private final HashSet<String> packages=new HashSet<>();
  SdkLibrary(File file)throws IOException{
   archive=new ZipFile(file);
   Enumeration<? extends ZipEntry> entries=archive.entries();
   while(entries.hasMoreElements()){
    String name=entries.nextElement().getName();
    int slash=name.lastIndexOf('/');
    while(slash>0){
     if(!packages.add(name.substring(0,slash)))break;
     slash=name.lastIndexOf('/',slash-1);
    }
   }
  }

  private static String path(char[][] pieces){
   StringBuilder path=new StringBuilder();
   if(pieces!=null)for(char[] part:pieces){
    if(path.length()>0)path.append('/');
    path.append(part);
   }
   return path.toString();
  }

  public NameEnvironmentAnswer findType(char[][] compoundName){return find(path(compoundName));}

  public NameEnvironmentAnswer findType(char[] name,char[][] packageName){
   String parent=path(packageName);
   return find(parent.isEmpty()?new String(name):parent+"/"+new String(name));
  }

  private NameEnvironmentAnswer find(String name){
   ZipEntry entry=archive.getEntry(name+".class");
   if(entry==null)return null;
   try(InputStream input=archive.getInputStream(entry);ByteArrayOutputStream data=new ByteArrayOutputStream()){
    byte[] buffer=new byte[8192];
    int count;
    while((count=input.read(buffer))!=-1)data.write(buffer,0,count);
    return new NameEnvironmentAnswer(new ClassFileReader(data.toByteArray(),name.toCharArray()),null);
   }catch(IOException | ClassFormatException invalid){
    throw new IllegalStateException("Could not read a bundled API class",invalid);
   }
  }

  public boolean isPackage(char[][] parent,char[] name){
   String prefix=path(parent);
   return packages.contains(prefix.isEmpty()?new String(name):prefix+"/"+new String(name));
  }

  public void cleanup(){}
  @Override public void close()throws IOException{archive.close();}
 }
}
