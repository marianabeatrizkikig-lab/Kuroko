package br.com.zeronexus.optimizer;

import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;

public class PrivilegedService extends Binder {
    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == 1) {
            data.enforceInterface("br.com.zeronexus.optimizer.PRIVILEGED");
            String command = data.readString();
            try {
                java.lang.Process process = Runtime.getRuntime().exec(new String[]{"sh", "-c", command});
                int result = process.waitFor();
                reply.writeNoException();
                reply.writeInt(result);
            } catch (Exception e) {
                reply.writeException(new RuntimeException(e));
            }
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }
}