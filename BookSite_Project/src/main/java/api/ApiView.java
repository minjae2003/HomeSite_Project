package api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import board.BoardVO;
import board.CommentVO;
import upload.BoardFileVO;
import util.RichText;

/**
 * DAO의 VO를 앱에 보낼 모양(Map)으로 바꾼다.
 * 작성자 로그인 아이디(writerId)는 내보내지 않는다. 주소는 모두 contextPath를 붙인 사이트 기준 경로다.
 */
final class ApiView {
    private ApiView() {}

    static final String NOTICE = "NOTICE";

    /** 목록용 요약. board: 게시판(FREE, TIP, QNA, RECIPE, NOTICE). 공지 목록처럼 VO에 게시판이 없으면 직접 넘긴다 */
    static Map<String, Object> summary(BoardVO vo, String board, String ctx) {
        String b = board != null ? board : vo.getCategory();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("num", vo.getNum());
        m.put("board", b);
        m.put("subject", vo.getSubject());
        m.put("writerNickname", vo.getWriterNickname());
        m.put("writerProfileUrl", profileUrl(ctx, vo.getWriterProfileImg()));
        m.put("readcount", vo.getReadcount());
        m.put("likeCount", vo.getLikeCount());
        m.put("commentCount", vo.getCommentCount());
        m.put("regDate", vo.getRegDate());
        notice(m, vo, b);
        return m;
    }

    /** 공지 글에만 공지 종류·고정·이벤트 표시를 붙인다 (일반 글은 키 자체가 없음) */
    private static void notice(Map<String, Object> m, BoardVO vo, String board) {
        if (!NOTICE.equals(board)) return;
        String t = vo.getNoticeType();
        if (!"FIX".equals(t) && !"EVENT".equals(t) && !"EVENT_FIX".equals(t)) t = "NORMAL";
        m.put("noticeType", t);
        m.put("pinned", vo.isNoticePinned());
        m.put("event", vo.isEvent());
    }

    /** 글 상세. contentHtml은 웹 글 보기(content.jsp)와 같은 방식으로 정리한 본문이다 */
    static Map<String, Object> detail(BoardVO vo, List<BoardFileVO> files, int commentCount, boolean liked, String ctx) {
        String board = vo.getCategory();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("num", vo.getNum());
        m.put("board", board);
        m.put("subject", vo.getSubject());
        m.put("writerNickname", vo.getWriterNickname());
        m.put("writerProfileUrl", profileUrl(ctx, vo.getWriterProfileImg()));
        m.put("readcount", vo.getReadcount());
        m.put("likeCount", vo.getLikeCount());
        m.put("commentCount", commentCount);
        m.put("regDate", vo.getRegDate());
        notice(m, vo, board);

        List<Map<String, Object>> attachments = new ArrayList<>();
        m.put("contentHtml", contentHtml(vo.getContent(), files, ctx, attachments));
        m.put("attachments", attachments);
        m.put("liked", liked);   // 로그인하지 않았으면 false
        m.put("webPath", ctx + (NOTICE.equals(board) ? "/noticeboard" : "/freeboard") + "/content.jsp?num=" + vo.getNum());
        return m;
    }

    /** me: 로그인한 회원 아이디(없으면 null). 내 댓글이면 mine=true (삭제 버튼 표시용) */
    static Map<String, Object> comment(CommentVO c, String me) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("commentNum", c.getCommentNum());
        m.put("writerNickname", c.getWriterNickname() != null ? c.getWriterNickname() : c.getWriter());
        m.put("content", c.getContent());   // 일반 텍스트. 앱은 TextView로 보여 준다
        m.put("regDate", c.getRegDate());
        m.put("mine", me != null && me.equals(c.getWriterId()));
        return m;
    }

    /** 로그인한 회원 정보 (본인에게만 보냄) */
    static Map<String, Object> member(member.MemberVO vo, String profileImg, boolean needsConsent, String ctx) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", vo.getId());
        m.put("nickname", vo.getNickname());
        m.put("role", vo.getRole());
        m.put("profileUrl", profileUrl(ctx, profileImg));
        m.put("needsConsent", needsConsent);
        return m;
    }

    /** 업로드 때 만든 파일명 형식만 주소로 만든다 (util.Avatar와 같은 규칙) */
    static String profileUrl(String ctx, String img) {
        if (img != null && img.matches("[0-9a-f]{32}\\.(jpg|jpeg|png|gif|webp)")) {
            return ctx + "/uploads/profile/" + img;
        }
        return null;
    }

    /** freeboard/content.jsp의 본문 처리와 같다. 문서 첨부는 attachments에 따로 담는다 */
    private static String contentHtml(String content, List<BoardFileVO> files, String ctx,
                                      List<Map<String, Object>> attachments) {
        boolean rich = RichText.isHtml(content);
        String html = rich
                ? RichText.sanitize(RichText.body(content))
                : RichText.linkify(esc(content));
        StringBuilder extra = new StringBuilder();
        int imgIdx = 0, vidIdx = 0;
        for (BoardFileVO f : files) {
            String url = ctx + f.getWebPath();
            if (f.isFile()) {
                Map<String, Object> a = new LinkedHashMap<>();
                a.put("name", f.getOriginalName());
                a.put("size", f.getFileSize());
                a.put("url", url);
                attachments.add(a);
                continue;
            }
            if (rich && f.isImage()) continue;
            String tag, placeholder;
            if (f.isImage()) {
                imgIdx++;
                placeholder = "[img" + imgIdx + "]";
                tag = "<img src=\"" + esc(url) + "\" alt=\"" + esc(f.getOriginalName()) + "\" class=\"post-media\">";
            } else {
                vidIdx++;
                placeholder = "[video" + vidIdx + "]";
                tag = "<video src=\"" + esc(url) + "\" controls class=\"post-media\"></video>";
            }
            if (html.contains(placeholder)) html = html.replace(placeholder, tag);
            else extra.append(tag);
        }
        return html + extra;
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("\"", "&quot;").replace("'", "&#39;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    /** 알림 한 건. 웹 알림 목록(mypage/notifications.jsp)과 같은 문장을 HTML 없이 만든다 */
    static Map<String, Object> notification(notification.NotificationVO n, String ctx) {
        String type = n.getType();
        String nick = n.getActorNickname();
        String subj = shorten(n.getBoardSubject(), 40);
        String title;
        if ("COMMENT".equals(type)) title = nick + "님이 내 글 \"" + subj + "\"에 댓글을 남겼어요";
        else if ("LIKE".equals(type)) title = nick + "님이 내 글 \"" + subj + "\"을(를) 추천했어요";
        else if ("NOTICE".equals(type)) title = "새 공지사항 \"" + subj + "\"이(가) 등록됐어요";
        else if ("INQUIRY".equals(type)) title = nick + "님이 새 문의 \"" + subj + "\"를 보냈어요";
        else if ("INQUIRY_REPLY".equals(type)) title = "내 문의 \"" + subj + "\"에 답변이 등록됐어요";
        else title = subj;

        String preview = n.getPreview() == null ? null : n.getPreview().trim();
        if (preview != null && preview.isEmpty()) preview = null;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("notiNum", n.getNotiNum());
        m.put("type", type);
        m.put("icon", n.getIcon());
        m.put("title", title);
        m.put("preview", preview == null ? null : shorten(preview, 80));
        m.put("read", n.isRead());
        m.put("regDate", n.getRegDate());
        if (n.isInquiry()) {
            // 문의는 앱에 화면이 없으므로 웹 화면으로
            m.put("webPath", ctx + n.getLinkPath());
        } else {
            m.put("boardNum", n.getBoardNum());
            m.put("postDeleted", n.getBoardType() == null);   // 글이 지워진 알림
        }
        return m;
    }

    private static String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }
}
