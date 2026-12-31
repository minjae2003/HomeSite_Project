package com.jachiclass.app.data.model;

/** 로그인한 회원 (본인 정보) */
public class Member {
    public String id;
    public String nickname;
    public String role;          // USER, ADMIN
    public String profileUrl;
    public boolean needsConsent;
    public Integer unreadCount;  // GET /api/me 에만 있음 (안 읽은 알림 수)

    public boolean isAdmin() { return "ADMIN".equals(role); }
}
