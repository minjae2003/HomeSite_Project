package com.jachiclass.app.data.model;

/** 알림 한 건 */
public class NotificationItem {
    public int notiNum;
    public String type;             // COMMENT, LIKE, NOTICE, INQUIRY, INQUIRY_REPLY
    public String icon;             // 이모지 (💬 👍 📢 ...)
    public String title;
    public String preview;          // 댓글 내용 등 (없으면 null)
    public boolean read;
    public String regDate;
    public int boardNum;            // 게시글 알림일 때
    public boolean postDeleted;     // 글이 지워진 알림
    public String webPath;          // 문의 알림일 때 웹 화면 경로
}
