package com.boxbooster.app;

import android.content.Context;

import com.boxbooster.app.adb.AdbConnection;
import com.boxbooster.app.adb.AdbKey;

import java.io.IOException;

/** اتصال واحد بـ ADB جوه البوكس نفسه، بيتعمل أول مرة ويفضل مفتوح طول ما البرنامج شغال. */
public final class Adb {

    public static final String HOST = "127.0.0.1";
    public static final int PORT = 5555;

    private static AdbConnection connection;

    private Adb() {
    }

    public static synchronized boolean isConnected() {
        return connection != null && !connection.isClosed();
    }

    public static synchronized void connect(Context ctx, AdbConnection.ApprovalListener listener) throws IOException {
        if (isConnected()) return;
        AdbKey key = AdbKey.loadOrCreate(ctx.getApplicationContext().getFilesDir());
        connection = AdbConnection.connect(HOST, PORT, key, "box-booster@tv", listener);
    }

    /** يشغّل أمر shell. لو الاتصال وقع بيحاول يوصل تاني مرة واحدة. */
    public static String run(Context ctx, String command) throws IOException {
        return run(ctx, command, 60_000);
    }

    public static synchronized String run(Context ctx, String command, int timeoutMs) throws IOException {
        if (!isConnected()) connect(ctx, null);
        try {
            return connection.shell(command, timeoutMs).trim();
        } catch (IOException first) {
            disconnect();
            connect(ctx, null);
            return connection.shell(command, timeoutMs).trim();
        }
    }

    public static synchronized void disconnect() {
        if (connection != null) connection.close();
        connection = null;
    }

    /** رسالة عربي مفهومة لأي خطأ في الاتصال. */
    public static String explain(Throwable e) {
        if (e instanceof AdbConnection.TlsRequiredException) {
            return "الجهاز طالب اتصال مشفّر. اقفل Wireless debugging وشغّل USB debugging بس، وبعدين جرّب تاني.";
        }
        if (e instanceof AdbConnection.NotApprovedException) {
            return "مفيش موافقة على رسالة \"Allow USB debugging\". دوس اتصل تاني، وعلّم على Always allow ودوس OK.";
        }
        if (e instanceof java.net.ConnectException) {
            return "الجهاز رافض الاتصال: اتأكد إن USB debugging شغال من Developer options. "
                    + "لو شغال ولسه مش راضي، شوف \"حل لو الاتصال مش راضي\" تحت.";
        }
        if (e instanceof java.net.SocketTimeoutException) {
            return "الجهاز مردّش في الوقت المحدد. جرّب تاني.";
        }
        return "حصل خطأ في الاتصال: " + e.getMessage();
    }
}
