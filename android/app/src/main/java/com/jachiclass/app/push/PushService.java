package com.jachiclass.app.push;

import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.jachiclass.app.MainActivity;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;

import java.util.Map;

/**
 * 서버(PushDispatcher)가 보낸 푸시를 받아 알림을 띄운다.
 * 서버는 "데이터 메시지"만 보내므로 앱이 켜져 있든 꺼져 있든 여기서 직접 알림을 만든다.
 * 데이터: notiNum, type, title, body(없을 수 있음), boardNum 또는 webPath
 */
public class PushService extends FirebaseMessagingService {

    public static final String EXTRA_NOTI_NUM = "push_notiNum";
    public static final String EXTRA_BOARD_NUM = "push_boardNum";
    public static final String EXTRA_WEB_PATH = "push_webPath";

    @Override
    public void onNewToken(@NonNull String token) {
        // 앱 재설치·데이터 삭제 등으로 기기 주소가 바뀌면 서버에 다시 알린다
        Push.register(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Push.notifyReceived();
        if (!Session.isLoggedIn()) return;          // 로그아웃한 뒤 늦게 도착한 푸시는 무시
        if (!Push.canNotify(this)) return;

        Map<String, String> d = message.getData();
        String title = d.get("title");
        if (title == null) return;
        int notiNum = parseInt(d.get("notiNum"));
        int boardNum = parseInt(d.get("boardNum"));
        String body = d.get("body");

        // 알림을 누르면 MainActivity가 받아서 해당 글(또는 문의 화면)을 연다
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_NOTI_NUM, notiNum)
                .putExtra(EXTRA_BOARD_NUM, boardNum)
                .putExtra(EXTRA_WEB_PATH, d.get("webPath"));
        PendingIntent pi = PendingIntent.getActivity(this, notiNum, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(this, Push.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(this, R.color.brand))
                .setContentTitle(title)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        if (body != null && !body.isEmpty()) {
            b.setContentText(body);
            b.setStyle(new NotificationCompat.BigTextStyle().bigText(body));
        }
        try {
            NotificationManagerCompat.from(this).notify(notiNum, b.build());
        } catch (SecurityException ignore) {
            // 알림 권한이 없으면 조용히 넘어감
        }
    }

    private static int parseInt(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
