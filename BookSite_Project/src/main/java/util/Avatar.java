package util;

/**
 * 작성자 프로필 사진(없으면 닉네임 첫 글자) 동그라미 HTML.
 * 파일명은 업로드 때 만든 형식(32자리 영문·숫자 + 이미지 확장자)만 허용해서 경로 조작·XSS를 막는다.
 */
public final class Avatar {
    private Avatar() {}

    private static final String[] COLORS = { "#f97316", "#3b82f6", "#10b981", "#8b5cf6", "#ec4899", "#14b8a6", "#f59e0b", "#6366f1" };

    /** size: "sm"(목록) 또는 "md"(글 상세) */
    public static String html(String contextPath, String profileImg, String nickname, String size) {
        String cls = "avatar avatar-" + ("md".equals(size) ? "md" : "sm");
        if (profileImg != null && profileImg.matches("[0-9a-f]{32}\\.(jpg|jpeg|png|gif|webp)")) {
            return "<img class=\"" + cls + "\" src=\"" + HtmlUtil.esc(contextPath) + "/uploads/profile/" + profileImg
                    + "\" alt=\"\" loading=\"lazy\">";
        }
        String name = nickname == null ? "" : nickname.trim();
        String initial = name.isEmpty() ? "?" : new String(Character.toChars(name.codePointAt(0)));
        String color = COLORS[Math.floorMod(name.hashCode(), COLORS.length)];
        return "<span class=\"" + cls + " avatar-initial\" style=\"background:" + color + "\" aria-hidden=\"true\">"
                + HtmlUtil.esc(initial) + "</span>";
    }
}
