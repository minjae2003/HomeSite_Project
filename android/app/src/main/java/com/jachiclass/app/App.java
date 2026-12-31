package com.jachiclass.app;

import android.app.Application;

import com.jachiclass.app.auth.Session;
import com.jachiclass.app.auth.TokenStore;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.push.Push;

/** 앱 시작 시 한 번: 토큰 저장소 → 로그인 상태 복원 → 서버 연결 준비 → 알림 채널 */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        TokenStore.init(this);
        Session.restore();
        ApiClient.init(this);
        Push.createChannel(this);
    }
}
