package api;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import member.MemberDAO;
import member.MemberVO;

/**
 * GET /app/session?code=일회용코드&next=/freeboard/writeForm.jsp
 * 앱 안 WebView가 처음 여는 주소. 코드가 맞으면 웹 로그인 세션을 만들고 next 페이지로 보낸다.
 * (member/loginPro.jsp와 같은 방식: 기존 세션을 버리고 새 세션에 id·nickname·role 저장)
 * 코드가 틀리거나 만료됐으면 로그인하지 않은 채로 next 페이지로 보낸다.
 */
@WebServlet("/app/session")
public class AppSessionServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("Referrer-Policy", "no-referrer");   // 코드가 다른 곳으로 새지 않게
        String next = safeNext(req.getParameter("next"));

        // 앱(WebView)에서 연 경우만 처리 (다른 사람이 만든 링크로 브라우저가 로그인되는 것 방지)
        String ua = req.getHeader("User-Agent");
        String memberId = ua != null && ua.contains(ApiServlet.APP_UA)
                ? WebSessionCodes.consume(req.getParameter("code")) : null;

        if (memberId != null) {
            MemberVO member = MemberDAO.getInstance().getMember(memberId);
            if (member != null && !member.isSuspended()) {
                HttpSession old = req.getSession(false);
                Object visitCounted = null;
                if (old != null) {
                    visitCounted = old.getAttribute(visit.VisitServlet.COUNTED);
                    old.invalidate();
                }
                HttpSession s = req.getSession(true);
                if (visitCounted != null) s.setAttribute(visit.VisitServlet.COUNTED, visitCounted);
                s.setAttribute("id", member.getId());
                s.setAttribute("nickname", member.getNickname());
                s.setAttribute("role", member.getRole());
            }
        }
        res.sendRedirect(req.getContextPath() + next);
    }

    /** 우리 사이트 안 경로만 허용 ("/"로 시작, "//"·"\"·주소 형식 금지) */
    static String safeNext(String next) {
        if (next == null || next.isEmpty() || next.length() > 300) return "/main/index.jsp";
        if (!next.startsWith("/") || next.startsWith("//") || next.contains("\\")
                || next.contains("://") || next.contains("\r") || next.contains("\n")) {
            return "/main/index.jsp";
        }
        return next;
    }
}
