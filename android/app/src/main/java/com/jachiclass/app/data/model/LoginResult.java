package com.jachiclass.app.data.model;

/** POST /api/auth/login */
public class LoginResult {
    public String token;
    public int expiresInDays;
    public Member member;
}
