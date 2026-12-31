package com.jachiclass.app.data.model;

/** 글 목록 한 줄 */
public class PostSummary {
    public int num;
    public String board;            // FREE, TIP, QNA, RECIPE, NOTICE
    public String subject;
    public String writerNickname;
    public String writerProfileUrl; // 사이트 기준 경로 (/HomeSite_Project/uploads/...) 또는 null
    public int readcount;
    public int likeCount;
    public int commentCount;
    public String regDate;          // "yyyy-MM-dd HH:mm:ss" 한국 시간
    // 공지 글에만 있음
    public String noticeType;       // NORMAL, FIX, EVENT, EVENT_FIX
    public Boolean pinned;
    public Boolean event;

    public boolean isPinned() { return pinned != null && pinned; }
    public boolean isEvent() { return event != null && event; }
}
