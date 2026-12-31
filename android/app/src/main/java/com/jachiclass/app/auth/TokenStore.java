package com.jachiclass.app.auth;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import com.google.gson.Gson;
import com.jachiclass.app.data.model.Member;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * 로그인 토큰 저장소.
 * - 토큰은 Android Keystore에 만든 AES-256-GCM 키로 암호화해서 SharedPreferences("auth")에 저장
 *   (키는 휴대폰 밖으로 꺼낼 수 없음. EncryptedSharedPreferences는 폐기되어 쓰지 않음)
 * - "auth" 파일은 backup_rules.xml / data_extraction_rules.xml에서 백업 제외 → 다른 폰으로 로그인이 옮겨지지 않음
 * - 닉네임 같은 화면 표시용 회원 정보는 비밀이 아니라서 같은 파일에 그대로 저장
 */
public final class TokenStore {
    private static final String PREFS = "auth";          // auth.xml (백업 제외 규칙과 이름이 같아야 함)
    private static final String KEY_TOKEN = "token";
    private static final String KEY_MEMBER = "member";
    private static final String KEY_ALIAS = "jachiclass_token_key";
    private static final String TRANSFORM = "AES/GCM/NoPadding";

    private static SharedPreferences prefs;
    private static String cached;
    private static boolean loaded;
    private static final Gson GSON = new Gson();

    private TokenStore() {}

    public static void init(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 저장된 토큰 (없으면 null). 복호화에 실패하면 저장값을 지운다 */
    public static synchronized String token() {
        if (!loaded) {
            loaded = true;
            String saved = prefs.getString(KEY_TOKEN, null);
            if (saved != null) {
                try {
                    cached = decrypt(saved);
                } catch (Exception e) {
                    cached = null;
                    prefs.edit().remove(KEY_TOKEN).remove(KEY_MEMBER).apply();
                }
            }
        }
        return cached;
    }

    public static synchronized void save(String token, Member member) {
        try {
            prefs.edit()
                    .putString(KEY_TOKEN, encrypt(token))
                    .putString(KEY_MEMBER, GSON.toJson(member))
                    .apply();
            cached = token;
        } catch (Exception e) {
            // 키스토어를 쓸 수 없는 기기: 이번 실행 동안만 로그인 유지
            cached = token;
        }
        loaded = true;
    }

    public static synchronized void saveMember(Member member) {
        prefs.edit().putString(KEY_MEMBER, GSON.toJson(member)).apply();
    }

    public static synchronized Member member() {
        String json = prefs.getString(KEY_MEMBER, null);
        if (json == null) return null;
        try {
            return GSON.fromJson(json, Member.class);
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized void clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_MEMBER).apply();
        cached = null;
        loaded = true;
    }

    // ---------- Android Keystore ----------

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias(KEY_ALIAS)) {
            KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build());
            return gen.generateKey();
        }
        return (SecretKey) ks.getKey(KEY_ALIAS, null);
    }

    private static String encrypt(String plain) throws Exception {
        Cipher c = Cipher.getInstance(TRANSFORM);
        c.init(Cipher.ENCRYPT_MODE, key());
        byte[] iv = c.getIV();
        byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
    }

    private static String decrypt(String saved) throws Exception {
        int i = saved.indexOf(':');
        byte[] iv = Base64.decode(saved.substring(0, i), Base64.NO_WRAP);
        byte[] ct = Base64.decode(saved.substring(i + 1), Base64.NO_WRAP);
        Cipher c = Cipher.getInstance(TRANSFORM);
        c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, iv));
        return new String(c.doFinal(ct), StandardCharsets.UTF_8);
    }
}
