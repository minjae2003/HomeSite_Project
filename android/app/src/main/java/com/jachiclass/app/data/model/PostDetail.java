package com.jachiclass.app.data.model;

import java.util.List;

/** 글 상세 */
public class PostDetail extends PostSummary {
    public String contentHtml;
    public List<Attachment> attachments;
    public boolean liked;
    public String webPath;          // 웹에서 이 글을 여는 경로 (공유용)
    public boolean canEdit;         // 글쓴이 본인 또는 관리자 (공지는 관리자만)
    public String editPath;         // 수정 화면 경로 (canEdit일 때만)

    public static class Attachment {
        public String name;
        public long size;
        public String url;
    }
}
