package com.jachiclass.app.data.model;

import java.util.List;

/** 댓글 한 개 */
public class Comment {
    public int commentNum;
    public String writerNickname;
    public String content;
    public String regDate;
    public boolean mine;

    /** GET·POST /api/boards/{num}/comments 응답 */
    public static class Page {
        public int boardNum;
        public List<Comment> items;
    }
}
