package com.jachiclass.app.auth;

import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;

import com.jachiclass.app.data.model.LoginResult;
import com.jachiclass.app.data.model.Member;

import java.util.concurrent.CopyOnWriteArrayList;

/** 지금 로그인한 회원. 로그인·로그아웃이 바뀌면 등록된 화면들에 알린다 */
public final class Session {

    public interface Listener {
        void onSessionChanged();
    }

    private static Member member;
    private static final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Session() {}

    /** 앱 시작 시 저장된 로그인 복원 */
    public static void restore() {
        member = TokenStore.token() != null ? TokenStore.member() : null;
    }

    public static boolean isLoggedIn() {
        return member != null && TokenStore.token() != null;
    }

    public static Member member() { return member; }

    public static boolean isAdmin() { return isLoggedIn() && member.isAdmin(); }

    public static void login(LoginResult result) {
        TokenStore.save(result.token, result.member);
        member = result.member;
        notifyChanged();
    }

    /** 서버에서 내 정보를 새로 받았을 때 (닉네임·프로필 변경 반영) */
    public static void update(Member m) {
        if (m == null || !isLoggedIn()) return;
        member = m;
        TokenStore.saveMember(m);
        notifyChanged();
    }

    /** 앱의 로그인만 지운다 (서버 토큰 폐기는 로그아웃 API가 따로 함) */
    public static void logoutLocal() {
        boolean was = member != null;
        TokenStore.clear();
        member = null;
        try {
            CookieManager.getInstance().removeAllCookies(null);   // WebView에 남은 웹 로그인도 정리
        } catch (Exception ignore) {
        }
        if (was) notifyChanged();
    }

    public static void addListener(Listener l) { listeners.addIfAbsent(l); }

    public static void removeListener(Listener l) { listeners.remove(l); }

    private static void notifyChanged() {
        MAIN.post(() -> {
            for (Listener l : listeners) l.onSessionChanged();
        });
    }
}
