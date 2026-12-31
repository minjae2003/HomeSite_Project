package com.jachiclass.app.data.model;

/** POST /api/auth/web-session: WebView가 열 일회용 로그인 주소 (60초) */
public class WebSession {
    public String url;              // 사이트 기준 경로 (/HomeSite_Project/app/session?code=...)
    public int expiresInSeconds;
}
