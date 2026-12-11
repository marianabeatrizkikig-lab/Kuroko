package br.com.zeronexus.optimizer;

import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

public final class PrivilegedService extends Binder {
  private static final String DESCRIPTOR="br.com.zeronexus.optimizer.PRIVILEGED";
  public PrivilegedService(){super();}
  @Override protected boolean onTransact(int code,Parcel data,Parcel reply,int flags)throws RemoteException{
    if(code!=1)return super.onTransact(code,data,reply,flags);
    data.enforceInterface(DESCRIPTOR);
    String mode=data.readString();
    String command=commandFor(mode);
    if(command==null){reply.writeNoException();reply.writeInt(2);reply.writeString("Ação desconhecida");return true;}
    Process process=null;
    try{
      process=new ProcessBuilder("sh","-c",command).redirectErrorStream(true).start();
      final Process running=process;
      final ByteArrayOutputStream output=new ByteArrayOutputStream();
      Thread reader=new Thread(()->{try(InputStream in=running.getInputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1)output.write(b,0,n);}catch(Exception ignored){}});
      reader.setDaemon(true);reader.start();
      boolean finished=process.waitFor(20,TimeUnit.SECONDS);
      if(!finished){process.destroyForcibly();reply.writeNoException();reply.writeInt(124);reply.writeString("Tempo limite excedido");return true;}
      reader.join(1000);
      reply.writeNoException();reply.writeInt(process.exitValue());reply.writeString(output.toString("UTF-8"));
    }catch(Exception e){if(process!=null)process.destroyForcibly();reply.writeNoException();reply.writeInt(1);reply.writeString(e.getClass().getSimpleName()+": "+e.getMessage());}
    return true;
  }
  private static String commandFor(String mode){
    if("performance".equals(mode))return "cmd power set-mode 0; settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5";
    if("balanced".equals(mode))return "cmd power set-mode 0; settings put global window_animation_scale 1.0; settings put global transition_animation_scale 1.0; settings put global animator_duration_scale 1.0";
    if("battery".equals(mode))return "cmd power set-mode 1; settings put global window_animation_scale 0.5; settings put global transition_animation_scale 0.5; settings put global animator_duration_scale 0.5";
    if("maintenance".equals(mode))return "cmd package bg-dexopt-job";
    return null;
  }
}