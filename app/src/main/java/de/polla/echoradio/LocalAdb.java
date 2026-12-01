package de.polla.echoradio;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

import javax.crypto.Cipher;

/**
 * Kleiner adb-Client: verbindet sich ueber "adb ueber Netzwerk" mit dem eigenen Geraet
 * (127.0.0.1:5555) und fuehrt dort Shell-Befehle aus, z. B. um die Hintergrundbeleuchtung
 * zu schalten. Beim ersten Mal fragt Android am Display "USB-Debugging zulassen?".
 */
final class LocalAdb {

    private static final String TAG = "EchoRadio";
    private static final String HOST = "127.0.0.1";
    private static final int PORT = 5555;

    private static final int A_CNXN = 0x4e584e43;
    private static final int A_AUTH = 0x48545541;
    private static final int A_OPEN = 0x4e45504f;
    private static final int A_OKAY = 0x59414b4f;
    private static final int A_CLSE = 0x45534c43;
    private static final int A_WRTE = 0x45545257;
    private static final int VERSION = 0x01000000;
    private static final int MAX_DATA = 4096;
    private static final int AUTH_TOKEN = 1;
    private static final int AUTH_SIGNATURE = 2;
    private static final int AUTH_RSAPUBLICKEY = 3;

    /** SHA-1-DigestInfo; davor kommt die PKCS#1-Typ-1-Auffuellung. */
    private static final byte[] SHA1_DIGEST_INFO = {
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14};

    /** Zustand fuer Anzeige und Log. */
    static volatile String state = "noch nicht verbunden";

    private LocalAdb() {
    }

    /** Wartet am Display auf "USB-Debugging zulassen". */
    static final class NotAuthorizedException extends IOException {
        NotAuthorizedException(String m) {
            super(m);
        }
    }

    /** Fuehrt einen Shell-Befehl aus und liefert die Ausgabe. */
    static synchronized String shell(Context c, String command) throws IOException {
        return service(c, "shell:" + command, true);
    }

    /** adbd als root neu starten (braucht "Gerootetes Debugging"). Liefert die Antwort von adbd. */
    static synchronized String root(Context c) throws IOException {
        return service(c, "root:", false);
    }

    private static String service(Context c, String service, boolean expectClose) throws IOException {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(HOST, PORT), 3000);
            s.setSoTimeout(10_000);
            DataInputStream in = new DataInputStream(s.getInputStream());
            OutputStream out = s.getOutputStream();
            connect(c, s, in, out);

            int localId = 1;
            send(out, A_OPEN, localId, 0, (service + "\0").getBytes(StandardCharsets.UTF_8));
            int remoteId = 0;
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            while (true) {
                Message m;
                try {
                    m = read(in);
                } catch (IOException e) {
                    // "root:" startet adbd neu und trennt dabei die Verbindung
                    if (!expectClose) {
                        break;
                    }
                    throw e;
                }
                if (m.command == A_OKAY) {
                    remoteId = m.arg0;
                } else if (m.command == A_WRTE) {
                    result.write(m.data);
                    send(out, A_OKAY, localId, m.arg0, null);
                } else if (m.command == A_CLSE) {
                    if (remoteId != 0) {
                        send(out, A_CLSE, localId, remoteId, null);
                    }
                    break;
                }
            }
            state = "verbunden";
            return result.toString("UTF-8");
        } catch (NotAuthorizedException e) {
            state = "bitte am Echo „USB-Debugging zulassen“ bestätigen (Haken bei „immer“)";
            throw e;
        } catch (java.net.ConnectException e) {
            state = "„ADB über Netzwerk“ ist aus (Entwickleroptionen)";
            throw e;
        } catch (IOException e) {
            state = "Fehler: " + e.getMessage();
            throw e;
        }
    }

    private static void connect(Context c, Socket s, DataInputStream in, OutputStream out) throws IOException {
        send(out, A_CNXN, VERSION, MAX_DATA, "host::echoradio\0".getBytes(StandardCharsets.UTF_8));
        KeyPair keys = keys(c);
        boolean signed = false;
        while (true) {
            Message m = read(in);
            if (m.command == A_CNXN) {
                return;
            }
            if (m.command != A_AUTH || m.arg0 != AUTH_TOKEN) {
                throw new IOException("Unerwartete Antwort von adbd");
            }
            if (!signed) {
                send(out, A_AUTH, AUTH_SIGNATURE, 0, sign(keys, m.data));
                signed = true;
            } else {
                // Schluessel noch nicht zugelassen: oeffentlichen Schluessel schicken, Android fragt am Display
                send(out, A_AUTH, AUTH_RSAPUBLICKEY, 0, publicKeyBytes(keys));
                state = "bitte am Echo „USB-Debugging zulassen“ bestätigen (Haken bei „immer“)";
                s.setSoTimeout(60_000);
                try {
                    Message ok = read(in);
                    if (ok.command == A_CNXN) {
                        s.setSoTimeout(10_000);
                        return;
                    }
                } catch (SocketTimeoutException e) {
                    // niemand hat bestaetigt
                }
                throw new NotAuthorizedException("Nicht zugelassen");
            }
        }
    }

    // ------------------------------------------------------------------ Nachrichten

    private static final class Message {
        int command;
        int arg0;
        int arg1;
        byte[] data;
    }

    private static void send(OutputStream out, int command, int arg0, int arg1, byte[] data) throws IOException {
        int len = data == null ? 0 : data.length;
        int sum = 0;
        if (data != null) {
            for (byte b : data) {
                sum += b & 0xff;
            }
        }
        ByteBuffer header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(command).putInt(arg0).putInt(arg1).putInt(len).putInt(sum).putInt(~command);
        out.write(header.array());
        if (len > 0) {
            out.write(data);
        }
        out.flush();
    }

    private static Message read(DataInputStream in) throws IOException {
        byte[] h = new byte[24];
        in.readFully(h);
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        Message m = new Message();
        m.command = b.getInt();
        m.arg0 = b.getInt();
        m.arg1 = b.getInt();
        int len = b.getInt();
        if (len < 0 || len > 1024 * 1024) {
            throw new IOException("Ungültige Nachricht von adbd");
        }
        m.data = new byte[len];
        in.readFully(m.data);
        return m;
    }

    // ------------------------------------------------------------------ Schluessel

    private static KeyPair keys(Context c) throws IOException {
        File priv = new File(c.getFilesDir(), "adbkey");
        File pub = new File(c.getFilesDir(), "adbkey.pub.der");
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            if (priv.isFile() && pub.isFile()) {
                return new KeyPair(
                        kf.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(pub.toPath()))),
                        kf.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(priv.toPath()))));
            }
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            KeyPair kp = gen.generateKeyPair();
            Files.write(priv.toPath(), kp.getPrivate().getEncoded());
            Files.write(pub.toPath(), kp.getPublic().getEncoded());
            return kp;
        } catch (GeneralSecurityException e) {
            throw new IOException("Schlüssel: " + e.getMessage(), e);
        }
    }

    /** RSA-Signatur wie adbd sie prueft: PKCS#1 v1.5 mit SHA-1-DigestInfo um das Token. */
    static byte[] sign(KeyPair keys, byte[] token) throws IOException {
        int k = 256; // 2048 Bit
        byte[] block = new byte[k];
        int tLen = SHA1_DIGEST_INFO.length + token.length;
        block[0] = 0x00;
        block[1] = 0x01;
        for (int i = 2; i < k - tLen - 1; i++) {
            block[i] = (byte) 0xff;
        }
        block[k - tLen - 1] = 0x00;
        System.arraycopy(SHA1_DIGEST_INFO, 0, block, k - tLen, SHA1_DIGEST_INFO.length);
        System.arraycopy(token, 0, block, k - token.length, token.length);
        try {
            Cipher cipher = Cipher.getInstance("RSA/ECB/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, keys.getPrivate());
            return cipher.doFinal(block);
        } catch (GeneralSecurityException e) {
            throw new IOException("Signatur: " + e.getMessage(), e);
        }
    }

    /** Oeffentlicher Schluessel im Android-Format (RSAPublicKey-Struktur, Base64) plus Name. */
    static byte[] publicKeyBytes(KeyPair keys) {
        RSAPublicKey pub = (RSAPublicKey) keys.getPublic();
        BigInteger r32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n = pub.getModulus();
        BigInteger rr = BigInteger.ONE.shiftLeft(2048).modPow(BigInteger.valueOf(2), n);
        BigInteger n0inv = n.mod(r32).modInverse(r32);
        ByteBuffer b = ByteBuffer.allocate(4 + 4 + 256 + 256 + 4).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(64);
        b.putInt(r32.subtract(n0inv).intValue());
        BigInteger x = n;
        for (int i = 0; i < 64; i++) {
            b.putInt(x.mod(r32).intValue());
            x = x.shiftRight(32);
        }
        x = rr;
        for (int i = 0; i < 64; i++) {
            b.putInt(x.mod(r32).intValue());
            x = x.shiftRight(32);
        }
        b.putInt(pub.getPublicExponent().intValue());
        String text = Base64.encodeToString(b.array(), Base64.NO_WRAP) + " echoradio@echo-show\0";
        return text.getBytes(StandardCharsets.UTF_8);
    }

    static void log(String msg, Throwable t) {
        Log.w(TAG, msg, t);
    }
}
