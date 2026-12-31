package com.jachiclass.app.data.model;

/** 서버 공통 응답 {"ok":true,"data":...} / {"ok":false,"error":"..."} */
public class ApiResponse<T> {
    public boolean ok;
    public T data;
    public String error;
}
