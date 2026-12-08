package com.boxbooster.app.adb;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.Cipher;

/**
 * مفتاح RSA بتاع البرنامج: ده اللي الجهاز بيسأل عليه في رسالة "Allow USB debugging?".
 * بيتعمل مرة واحدة ويتحفظ، عشان "Always allow" تفضل شغالة.
 */
public final class AdbKey {

    /** SHA-1 DigestInfo: adbd بيتحقق من التوقيع بـ RSA_verify(NID_sha1, token). */
    private static final byte[] SHA1_DIGEST_INFO = {
            0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
    };
    private static final int KEY_BYTES = 256; // RSA-2048

    private final PrivateKey privateKey;
    private final RSAPublicKey publicKey;

    private AdbKey(PrivateKey privateKey, RSAPublicKey publicKey) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    public static synchronized AdbKey loadOrCreate(File dir) throws IOException {
        File privFile = new File(dir, "adbkey");
        File pubFile = new File(dir, "adbkey.pub.der");
        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            if (privFile.isFile() && pubFile.isFile()) {
                PrivateKey priv = kf.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(privFile.toPath())));
                RSAPublicKey pub = (RSAPublicKey) kf.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(pubFile.toPath())));
                return new AdbKey(priv, pub);
            }
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            KeyPair kp = gen.generateKeyPair();
            Files.write(privFile.toPath(), kp.getPrivate().getEncoded());
            Files.write(pubFile.toPath(), kp.getPublic().getEncoded());
            return new AdbKey(kp.getPrivate(), (RSAPublicKey) kp.getPublic());
        } catch (GeneralSecurityException e) {
            throw new IOException("RSA key error: " + e.getMessage(), e);
        }
    }

    /** توقيع الـ token (20 بايت) بحشو PKCS#1 v1.5 نوع 1، زي adb على الكمبيوتر بالظبط. */
    public byte[] sign(byte[] token) throws IOException {
        try {
            int padLen = KEY_BYTES - SHA1_DIGEST_INFO.length - token.length;
            byte[] block = new byte[KEY_BYTES];
            block[0] = 0x00;
            block[1] = 0x01;
            for (int i = 2; i < padLen - 1; i++) block[i] = (byte) 0xff;
            block[padLen - 1] = 0x00;
            System.arraycopy(SHA1_DIGEST_INFO, 0, block, padLen, SHA1_DIGEST_INFO.length);
            System.arraycopy(token, 0, block, padLen + SHA1_DIGEST_INFO.length, token.length);
            Cipher c = Cipher.getInstance("RSA/ECB/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, privateKey);
            return c.doFinal(block);
        } catch (GeneralSecurityException e) {
            throw new IOException("sign failed: " + e.getMessage(), e);
        }
    }

    /** المفتاح العام بصيغة adb: base64(RSAPublicKey struct) + " name" + '\0'. */
    public byte[] adbPublicKey(String name) {
        BigInteger n = publicKey.getModulus();
        BigInteger r32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n0inv = n.mod(r32).modInverse(r32).negate().mod(r32);
        BigInteger rr = BigInteger.ONE.shiftLeft(KEY_BYTES * 8 * 2).mod(n);

        ByteBuffer bb = ByteBuffer.allocate(4 + 4 + KEY_BYTES + KEY_BYTES + 4).order(ByteOrder.LITTLE_ENDIAN);
        bb.putInt(KEY_BYTES / 4);
        bb.putInt(n0inv.intValue());
        bb.put(littleEndian(n));
        bb.put(littleEndian(rr));
        bb.putInt(publicKey.getPublicExponent().intValue());

        String s = Base64.getEncoder().encodeToString(bb.array()) + " " + name;
        byte[] txt = s.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[txt.length + 1];
        System.arraycopy(txt, 0, out, 0, txt.length);
        return out;
    }

    static byte[] littleEndian(BigInteger v) {
        byte[] be = v.toByteArray();
        byte[] le = new byte[KEY_BYTES];
        for (int i = 0; i < KEY_BYTES && i < be.length; i++) {
            le[i] = be[be.length - 1 - i];
        }
        return le;
    }

    /** للاختبار بس. */
    public RSAPublicKey publicKey() {
        return publicKey;
    }
}
