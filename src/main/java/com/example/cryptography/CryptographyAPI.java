package com.example.cryptography;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaAPI;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.Map;

public class CryptographyAPI implements ILuaAPI {
    private final String ALGO = "AES/GCM/NoPadding";
    public final int AES_KEY_SIZE = 256;
    public final int GCM_IV_LENGTH = 12;
    public final int TLEN = 128;

    @Override
    public String[] getNames() {
        return new String[]{"crypto", "cryptography"};
    }

    private Key generateKey(String key_string) throws NoSuchAlgorithmException, NoSuchProviderException {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        SecureRandom sr = SecureRandom.getInstance("SHA1PRNG", "SUN");
        sr.setSeed(key_string.getBytes(StandardCharsets.UTF_8));
        kg.init(AES_KEY_SIZE, sr);
        return kg.generateKey();
    }

    private String bytesToHexString(byte[] src) {
        if (src == null || src.length == 0) return null;
        StringBuilder sb = new StringBuilder();
        for (byte b : src) {
            String hv = Integer.toHexString(b & 0xFF);
            if (hv.length() < 2) sb.append(0);
            sb.append(hv);
        }
        return sb.toString().toUpperCase();
    }

    private byte[] hexStringToBytes(String src) {
        if (src == null || src.isEmpty()) return null;
        src = src.toUpperCase();
        int len = src.length() / 2;
        char[] hexChars = src.toCharArray();
        byte[] b = new byte[len];
        for (int i = 0; i < len; i++) {
            int pos = i * 2;
            b[i] = (byte) (charToByte(hexChars[pos]) << 4 | charToByte(hexChars[pos + 1]));
        }
        return b;
    }

    private byte charToByte(char c) {
        return (byte) "0123456789ABCDEF".indexOf(c);
    }

    @LuaFunction
    public final Object SHA512HASH(IArguments raw_data) throws LuaException {
        try {
            MessageDigest sha512 = MessageDigest.getInstance("SHA3-512");
            sha512.update(raw_data.getString(0).getBytes(StandardCharsets.UTF_8));
            byte[] hash = sha512.digest();
            return bytesToHexString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new LuaException("SHA-512 not available");
        }
    }

    @LuaFunction
    public final Object SHA256HASH(IArguments raw_data) throws LuaException {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA3-256");
            sha256.update(raw_data.getString(0).getBytes(StandardCharsets.UTF_8));
            byte[] hash = sha256.digest();
            return bytesToHexString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new LuaException("SHA-256 not available");
        }
    }

    @LuaFunction
    public final Object AESGCMEncrypt(IArguments args) throws LuaException {
        try {
            Cipher cipher = Cipher.getInstance(ALGO);
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom sr = new SecureRandom();
            sr.nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, generateKey(args.getString(1)), new GCMParameterSpec(TLEN, iv));
            byte[] textBytes = args.getString(0).getBytes(StandardCharsets.UTF_8);
            byte[] encryptBytes = cipher.doFinal(textBytes);
            byte[] msg = new byte[GCM_IV_LENGTH + encryptBytes.length];
            System.arraycopy(iv, 0, msg, 0, GCM_IV_LENGTH);
            System.arraycopy(encryptBytes, 0, msg, GCM_IV_LENGTH, encryptBytes.length);
            return bytesToHexString(msg);
        } catch (Exception e) {
            throw new LuaException("AES-GCM encryption failed: " + e.getMessage());
        }
    }

    @LuaFunction
    public final Object AESGCMDecrypt(IArguments args) throws LuaException {
        try {
            byte[] bytes = hexStringToBytes(args.getString(0));
            if (bytes == null || bytes.length < GCM_IV_LENGTH) throw new LuaException("Invalid ciphertext");
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] content = new byte[bytes.length - GCM_IV_LENGTH];
            System.arraycopy(bytes, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(bytes, GCM_IV_LENGTH, content, 0, content.length);
            Cipher cipher = Cipher.getInstance(ALGO);
            cipher.init(Cipher.DECRYPT_MODE, generateKey(args.getString(1)), new GCMParameterSpec(TLEN, iv));
            byte[] finals = cipher.doFinal(content);
            return new String(finals, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new LuaException("AES-GCM decryption failed: " + e.getMessage());
        }
    }

    @LuaFunction
    public final Map<String, String> GenECDHKeypair() throws LuaException {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC");
            ECGenParameterSpec ecSpec = new ECGenParameterSpec("secp256r1");
            kpg.initialize(ecSpec);
            KeyPair kp = kpg.generateKeyPair();
            String pri = bytesToHexString(kp.getPrivate().getEncoded());
            String pub = bytesToHexString(kp.getPublic().getEncoded());
            Map<String, String> map = new HashMap<>();
            map.put("pri", pri);
            map.put("pub", pub);
            return map;
        } catch (Exception e) {
            throw new LuaException("ECDH keypair generation failed: " + e.getMessage());
        }
    }

    @LuaFunction
    public final Object GetECDHFinalKey(IArguments args) throws LuaException {
        try {
            X509EncodedKeySpec x509 = new X509EncodedKeySpec(hexStringToBytes(args.getString(0)));
            PKCS8EncodedKeySpec pkcs = new PKCS8EncodedKeySpec(hexStringToBytes(args.getString(1)));
            KeyFactory kf = KeyFactory.getInstance("EC");
            PublicKey pk = kf.generatePublic(x509);
            PrivateKey priK = kf.generatePrivate(pkcs);
            KeyAgreement kam = KeyAgreement.getInstance("ECDH");
            kam.init(priK);
            kam.doPhase(pk, true);
            byte[] sSecret = kam.generateSecret();
            return bytesToHexString(sSecret);
        } catch (Exception e) {
            throw new LuaException("ECDH key agreement failed: " + e.getMessage());
        }
    }

    @LuaFunction
    public final String MakeECDSASign(IArguments args) throws LuaException {
        try {
            String input = args.getString(0);
            String pri = args.getString(1);
            Signature sign = Signature.getInstance("SHA256withECDSA");
            PKCS8EncodedKeySpec pkcs = new PKCS8EncodedKeySpec(hexStringToBytes(pri));
            KeyFactory kf = KeyFactory.getInstance("EC");
            PrivateKey key = kf.generatePrivate(pkcs);
            sign.initSign(key);
            sign.update(input.getBytes());
            byte[] signedBytes = sign.sign();
            return bytesToHexString(signedBytes);
        } catch (Exception e) {
            throw new LuaException("ECDSA signing failed: " + e.getMessage());
        }
    }

    @LuaFunction
    public final boolean CheckECDSASign(IArguments args) throws LuaException {
        try {
            String input = args.getString(0);
            String pub = args.getString(1);
            String data = args.getString(2);
            Signature signature = Signature.getInstance("SHA256withECDSA");
            X509EncodedKeySpec x509 = new X509EncodedKeySpec(hexStringToBytes(pub));
            KeyFactory kf = KeyFactory.getInstance("EC");
            PublicKey key = kf.generatePublic(x509);
            signature.initVerify(key);
            signature.update(data.getBytes());
            return signature.verify(hexStringToBytes(input));
        } catch (Exception e) {
            return false;
        }
    }

    @LuaFunction
    public final String Salt() {
        try {
            SecureRandom sr = SecureRandom.getInstanceStrong();
            byte[] b = new byte[128];
            sr.nextBytes(b);
            return bytesToHexString(b);
        } catch (NoSuchAlgorithmException e) {
            return "";
        }
    }
}