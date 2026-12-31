package com.jachiclass.app.push;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessaging;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;

/**
 * 푸시 알림 공통 처리
 * - 알림 채널 만들기 (앱 시작 때)
 * - 이 기기의 FCM 토큰을 서버에 등록 (로그인했을 때, 앱을 켤 때, 토큰이 바뀌었을 때)
 *   → 서버는 이 앱 로그인에 토큰을 붙여 두고, 새 알림이 생기면 이 기기로 푸시를 보낸다
 * - 로그아웃하면 서버에서 이 앱 로그인 자체가 지워지므로 푸시도 같이 멈춘다
 */
public final class Push {
    private Push() {}

    public static final String CHANNEL_ID = "activity";

    /** 앱이 켜져 있을 때 푸시가 오면 알림 숫자를 새로 받도록 (MainActivity가 등록) */
    public static Runnable onReceived;

    public static void createChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                ctx.getString(R.string.push_channel_name), NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription(ctx.getString(R.string.push_channel_desc));
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(ch);
    }

    /** 알림을 보여 줘도 되는지 (Android 13부터는 사용자 허락 필요) */
    public static boolean canNotify(Context ctx) {
        return Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    /** 로그인돼 있으면 이 기기의 FCM 토큰을 서버에 등록 */
    public static void sync() {
        if (!Session.isLoggedIn()) return;
        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(Push::register);
        } catch (Exception ignore) {
            // google-services.json이 없거나 구글 서비스가 없는 기기
        }
    }

    /** 서버에 토큰 등록 (실패해도 다음에 앱을 켤 때 다시 시도) */
    static void register(String token) {
        if (token == null || !Session.isLoggedIn()) return;
        ApiClient.api().pushToken(token).enqueue(new ApiCallback<Object>() {
            @Override
            public void onSuccess(Object data) {
            }

            @Override
            public void onError(String message, int httpCode) {
            }
        });
    }

    static void notifyReceived() {
        Runnable r = onReceived;
        if (r != null) new Handler(Looper.getMainLooper()).post(r);
    }
}
