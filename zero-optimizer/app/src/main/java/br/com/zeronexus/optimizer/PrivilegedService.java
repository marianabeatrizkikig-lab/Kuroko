package br.com.zeronexus.optimizer;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

/** Shizuku UserService entry point. The service must be an Android Service,
 * not a Binder subclass; Shizuku instantiates it in the privileged process. */
public final class PrivilegedService extends Service {
    private final IBinder binder = new CommandBinder();

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    private static final class CommandBinder extends Binder {
        private static final String DESCRIPTOR = "br.com.zeronexus.optimizer.PRIVILEGED";

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                throws RemoteException {
            if (code != 1) return super.onTransact(code, data, reply, flags);
            data.enforceInterface(DESCRIPTOR);
            String profile = data.readString();
            try {
                String command = commandFor(profile);
                if (command == null) throw new IllegalArgumentException("Perfil inválido");
                Process process = new ProcessBuilder("sh", "-c", command)
                        .redirectErrorStream(true).start();
                byte[] buffer = new byte[1024];
                while (process.getInputStream().read(buffer) != -1) { /* drain output */ }
                int result = process.waitFor();
                reply.writeNoException();
                reply.writeInt(result);
            } catch (Exception e) {
                reply.writeException(new RuntimeException(e));
            }
            return true;
        }

        private static String commandFor(String profile) {
            if ("performance".equals(profile)) {
                return "cmd power set-mode 0; settings put global window_animation_scale 0.5; "
                     + "settings put global transition_animation_scale 0.5; "
                     + "settings put global animator_duration_scale 0.5";
            }
            if ("balanced".equals(profile)) {
                return "cmd power set-mode 0; settings put global window_animation_scale 1.0; "
                     + "settings put global transition_animation_scale 1.0; "
                     + "settings put global animator_duration_scale 1.0";
            }
            if ("battery".equals(profile)) {
                return "cmd power set-mode 1; settings put global window_animation_scale 0.5; "
                     + "settings put global transition_animation_scale 0.5; "
                     + "settings put global animator_duration_scale 0.5";
            }
            if ("maintenance".equals(profile)) return "cmd package bg-dexopt-job";
            return null;
        }
    }
}