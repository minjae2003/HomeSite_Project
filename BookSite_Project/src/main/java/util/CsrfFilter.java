package util;

import java.io.IOException;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** 모든 POST 요청의 CSRF 토큰 검사. ※ 상태를 바꾸는 기능은 반드시 POST로만 받을 것 */
@WebFilter("/*")
public class CsrfFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        if ("POST".equalsIgnoreCase(request.getMethod()) && !isAppApi(request)) {
            if (request.getCharacterEncoding() == null) request.setCharacterEncoding("UTF-8");

            if (!CsrfUtil.isValid(request)) {
                reject(request, response);
                return;
            }
        }
        chain.doFilter(req, res);
    }

    /**
     * 앱 API(/api/)는 세션 쿠키가 아니라 Authorization 헤더의 토큰으로만 로그인을 확인한다.
     * 다른 사이트가 브라우저에게 이 헤더를 붙이게 할 수는 없으므로 CSRF 토큰 검사가 필요 없다.
     * (api.ApiServlet은 세션을 쓰지 않는다)
     */
    private static boolean isAppApi(HttpServletRequest request) {
        // getRequestURI()는 "/api/../member/loginPro.jsp" 같은 원본 주소를 그대로 주므로 쓰지 않는다.
        // getServletPath()는 Tomcat이 정리한 뒤 실제로 연결된 서블릿 기준 경로라서 /api/* 서블릿일 때만 "/api"다.
        return "/api".equals(request.getServletPath());
    }

    private void reject(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        String msg = "요청이 만료되었거나 올바르지 않습니다. 페이지를 새로고침한 뒤 다시 시도해 주세요.";

        if (request.getHeader(CsrfUtil.HEADER) != null) {
            response.setContentType("application/json; charset=UTF-8");
            response.getWriter().write("{\"ok\":false,\"message\":\"" + msg + "\"}");
            return;
        }
        response.setContentType("text/html; charset=UTF-8");
        response.getWriter().write("<script>alert('" + msg + "'); history.back();</script>");
    }

    @Override public void init(FilterConfig filterConfig) {}
    @Override public void destroy() {}
}
