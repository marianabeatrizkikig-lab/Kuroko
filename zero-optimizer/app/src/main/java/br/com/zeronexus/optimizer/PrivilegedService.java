package br.com.zeronexus.optimizer;

import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Shizuku UserService entry point.
 * A Shizuku UserService class must itself implement IBinder; it is not an
 * Android Service and must not be registered as one in AndroidManifest.xml.
 */
public final class PrivilegedService extends Binder {
    private static final String DESCRIPTOR = "br.com.zeronexus.optimizer.PRIVILEGED";
    private static final int TRANSACTION_RUN = 1;
    private static final int TRANSACTION_DESTROY = 16777115;

    public PrivilegedService() {
        super();
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
            throws RemoteException {
        if (code == TRANSACTION_DESTROY) {
            System.exit(0);
            return true;
        }
        if (code != TRANSACTION_RUN) {
            return super.onTransact(code, data, reply, flags);
        }

        data.enforceInterface(DESCRIPTOR);
        String profile = data.readString();

        try {
            String command = commandFor(profile);
            if (command == null) {
                throw new IllegalArgumentException("Perfil inválido");
            }

            Process process = new ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true)
                    .start();

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (InputStream stream = process.getInputStream()) {
                byte[] buffer = new byte[1024];
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    output.write(buffer, 0, count);
                }
            }

            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new IllegalStateException("O comando excedeu 20 segundos");
            }

            reply.writeNoException();
            reply.writeInt(process.exitValue());
            reply.writeString(output.toString(StandardCharsets.UTF_8.name()));
        } catch (Exception e) {
            reply.writeException(new RuntimeException(e));
        }
        return true;
    }

    private static String commandFor(String profile) {
        if ("performance".equals(profile)) {
            return "cmd power set-mode 0; "
                    + "settings put global window_animation_scale 0.5; "
                    + "settings put global transition_animation_scale 0.5; "
                    + "settings put global animator_duration_scale 0.5";
        }
        if ("balanced".equals(profile)) {
            return "cmd power set-mode 0; "
                    + "settings put global window_animation_scale 1.0; "
                    + "settings put global transition_animation_scale 1.0; "
                    + "settings put global animator_duration_scale 1.0";
        }
        if ("battery".equals(profile)) {
            return "cmd power set-mode 1; "
                    + "settings put global window_animation_scale 0.5; "
                    + "settings put global transition_animation_scale 0.5; "
                    + "settings put global animator_duration_scale 0.5";
        }
        if ("maintenance".equals(profile)) {
            return "cmd package bg-dexopt-job";
        }
        return null;
    }
}