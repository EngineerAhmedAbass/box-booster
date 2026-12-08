package com.boxbooster.app.adb;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * عميل بروتوكول ADB صغير: بيتصل بـ adbd اللي على البوكس نفسه ويشغّل أوامر shell.
 * أوامر الـ shell دي هي اللي ليها صلاحية تغيّر الإعدادات وتعطّل التطبيقات.
 */
public final class AdbConnection implements Closeable {

    static final int CNXN = 0x4e584e43;
    static final int AUTH = 0x48545541;
    static final int OPEN = 0x4e45504f;
    static final int OKAY = 0x59414b4f;
    static final int CLSE = 0x45534c43;
    static final int WRTE = 0x45545257;
    static final int STLS = 0x534c5453;

    static final int AUTH_TOKEN = 1;
    static final int AUTH_SIGNATURE = 2;
    static final int AUTH_RSAPUBLICKEY = 3;

    static final int VERSION = 0x01000001;
    static final int MAX_PAYLOAD = 256 * 1024;

    /** بيتنادى لما الجهاز يعرض رسالة "Allow USB debugging?" ومستنّي موافقة. */
    public interface ApprovalListener {
        void onWaitingForApproval();
    }

    /** الجهاز طالب اتصال مشفّر (Wireless debugging) وده مش مدعوم. */
    public static final class TlsRequiredException extends IOException {
        TlsRequiredException() {
            super("device requires TLS");
        }
    }

    /** المستخدم مدّاش موافقة على الرسالة في الوقت المحدد. */
    public static final class NotApprovedException extends IOException {
        NotApprovedException() {
            super("not approved on device");
        }
    }

    static final class Message {
        int command, arg0, arg1;
        byte[] data;
    }

    private final Socket socket;
    private final DataInputStream in;
    private final OutputStream out;
    private int nextLocalId = 1;
    private int maxPayload = 4096;

    private AdbConnection(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new DataInputStream(socket.getInputStream());
        this.out = socket.getOutputStream();
    }

    public static AdbConnection connect(String host, int port, AdbKey key, String keyName,
                                        ApprovalListener listener) throws IOException {
        Socket s = new Socket();
        s.setTcpNoDelay(true);
        s.connect(new InetSocketAddress(host, port), 5000);
        AdbConnection c = new AdbConnection(s);
        try {
            c.handshake(key, keyName, listener);
            return c;
        } catch (IOException e) {
            c.close();
            throw e;
        }
    }

    private void handshake(AdbKey key, String keyName, ApprovalListener listener) throws IOException {
        socket.setSoTimeout(10_000);
        send(CNXN, VERSION, MAX_PAYLOAD, "host::\0".getBytes(StandardCharsets.UTF_8));
        boolean sentSignature = false;
        boolean sentPublicKey = false;
        while (true) {
            Message m;
            try {
                m = read();
            } catch (SocketTimeoutException e) {
                if (sentPublicKey) throw new NotApprovedException();
                throw e;
            }
            if (m.command == CNXN) {
                maxPayload = Math.max(4096, Math.min(m.arg1, MAX_PAYLOAD));
                socket.setSoTimeout(0);
                return;
            } else if (m.command == STLS) {
                throw new TlsRequiredException();
            } else if (m.command == AUTH && m.arg0 == AUTH_TOKEN) {
                if (!sentSignature) {
                    sentSignature = true;
                    send(AUTH, AUTH_SIGNATURE, 0, key.sign(m.data));
                } else if (!sentPublicKey) {
                    // المفتاح لسه مش معروف للجهاز: هيظهر طلب الموافقة على الشاشة
                    sentPublicKey = true;
                    send(AUTH, AUTH_RSAPUBLICKEY, 0, key.adbPublicKey(keyName));
                    if (listener != null) listener.onWaitingForApproval();
                    socket.setSoTimeout(120_000);
                } else {
                    throw new NotApprovedException();
                }
            }
        }
    }

    /** يشغّل أمر shell ويرجّع الناتج كله (stdout + stderr). */
    public synchronized String shell(String command, int timeoutMs) throws IOException {
        int localId = nextLocalId++;
        socket.setSoTimeout(timeoutMs);
        try {
            send(OPEN, localId, 0, ("shell:" + command + "\0").getBytes(StandardCharsets.UTF_8));
            int remoteId = 0;
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            while (true) {
                Message m = read();
                if (m.arg1 != localId) continue; // رسالة قديمة مش بتاعتنا
                if (m.command == OKAY) {
                    remoteId = m.arg0;
                } else if (m.command == WRTE) {
                    remoteId = m.arg0;
                    result.write(m.data);
                    send(OKAY, localId, remoteId, null);
                } else if (m.command == CLSE) {
                    if (remoteId != 0) send(CLSE, localId, remoteId, null);
                    if (remoteId == 0 && result.size() == 0) {
                        throw new IOException("device refused to open shell");
                    }
                    return result.toString("UTF-8");
                }
            }
        } finally {
            socket.setSoTimeout(0);
        }
    }

    public int maxPayload() {
        return maxPayload;
    }

    public boolean isClosed() {
        return socket.isClosed();
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }

    // ---- الرسائل ----

    private void send(int command, int arg0, int arg1, byte[] data) throws IOException {
        out.write(encode(command, arg0, arg1, data));
        out.flush();
    }

    static byte[] encode(int command, int arg0, int arg1, byte[] data) {
        int len = data == null ? 0 : data.length;
        ByteBuffer bb = ByteBuffer.allocate(24 + len).order(ByteOrder.LITTLE_ENDIAN);
        bb.putInt(command);
        bb.putInt(arg0);
        bb.putInt(arg1);
        bb.putInt(len);
        bb.putInt(checksum(data));
        bb.putInt(~command);
        if (data != null) bb.put(data);
        return bb.array();
    }

    static int checksum(byte[] data) {
        if (data == null) return 0;
        int sum = 0;
        for (byte b : data) sum += b & 0xff;
        return sum;
    }

    private Message read() throws IOException {
        return decode(in);
    }

    static Message decode(DataInputStream in) throws IOException {
        byte[] header = new byte[24];
        in.readFully(header);
        ByteBuffer bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        Message m = new Message();
        m.command = bb.getInt();
        m.arg0 = bb.getInt();
        m.arg1 = bb.getInt();
        int len = bb.getInt();
        bb.getInt(); // checksum
        int magic = bb.getInt();
        if (magic != ~m.command) throw new IOException("bad adb header");
        if (len < 0 || len > 16 * 1024 * 1024) throw new IOException("bad adb length " + len);
        m.data = new byte[len];
        in.readFully(m.data);
        return m;
    }
}
