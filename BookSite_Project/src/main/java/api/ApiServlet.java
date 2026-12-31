package api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import board.BoardDAO;
import board.BoardVO;
import board.CommentDAO;
import board.CommentVO;
import member.ConsentDAO;
import member.LoginLimiter;
import member.MemberDAO;
import member.MemberVO;
import mypage.ProfileDAO;
import notification.NotificationDAO;
import notification.NotificationVO;
import mypage.ProfileVO;
import upload.BoardFileDAO;
import upload.BoardFileVO;
import util.ClientIp;
import util.Json;
import util.SiteInfo;
import visit.VisitDAO;

/**
 * 모바일 앱용 JSON API. /api/ 아래 주소를 모두 여기서 나눠 처리한다.
 * 응답: 성공 {"ok":true,"data":...}, 실패 {"ok":false,"error":"..."} (오류도 HTML 오류 페이지가 아니라 JSON)
 *
 * 로그인은 세션 쿠키를 쓰지 않고 "Authorization: Bearer 토큰" 헤더로만 확인한다.
 * 그래서 다른 사이트가 브라우저 쿠키로 몰래 요청을 보내도(CSRF) 로그인한 것으로 처리되지 않는다.
 * ※ 이 클래스에서 request.getSession()을 쓰지 말 것 (CsrfFilter가 /api/는 검사하지 않음)
 *
 *   POST /api/auth/login      id, password, device(선택)  → 토큰 발급
 *   POST /api/auth/logout     (로그인 필요)                → 이 기기 토큰 폐기
 *   GET  /api/me              (로그인 필요)                → 내 정보
 *   GET  /api/home
 *   GET  /api/boards?board=ALL|BEST|FREE|TIP|QNA|RECIPE|NOTICE&tab=ALL|EVENT&page=1&keyword=
 *   GET  /api/boards/{num}            로그인했으면 liked에 내 좋아요 여부
 *   GET  /api/boards/{num}/comments   로그인했으면 mine에 내 댓글 여부
 *   POST /api/boards/{num}/comments   (로그인 필요) content → 댓글 쓰기, 바뀐 댓글 목록을 돌려줌
 *   DELETE /api/boards/{num}/comments/{commentNum}  (로그인 필요) 내 댓글 삭제 (관리자는 모든 댓글)
 *   POST /api/boards/{num}/like       (로그인 필요) 좋아요 켜기/끄기
 *   POST /api/auth/web-session (로그인 필요) next=/웹경로 → 앱 안 웹 화면 로그인용 일회용 주소
 *   GET  /api/notifications?page=1    (로그인 필요) 내 알림 목록 (20개씩)
 *   POST /api/notifications/{num}/read (로그인 필요) 읽음 처리
 *   POST /api/notifications/read-all   (로그인 필요) 모두 읽음
 *   GET  /api/app/version             최신 앱 버전·최소 지원 버전
 *   DELETE /api/boards/{num}           (글쓴이 본인 또는 관리자) 글 삭제. 공지는 관리자만
 *   POST /api/push/token   (로그인 필요) token=FCM 기기 토큰 → 푸시 받기 / 빈 값이면 푸시 끄기
 */
@WebServlet("/api/*")
public class ApiServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;

    static final int PAGE_SIZE = 20;
    /** 앱이 보내는 User-Agent 앞부분. 이 값일 때만 조회수를 센다 (봇·주소창 접근 제외) */
    static final String APP_UA = "JachiclassApp/";

    private static final List<String> BOARDS = Arrays.asList("ALL", "BEST", "FREE", "TIP", "QNA", "RECIPE", "NOTICE");
    private static final Pattern DETAIL = Pattern.compile("/boards/(\\d{1,9})");
    private static final Pattern COMMENTS = Pattern.compile("/boards/(\\d{1,9})/comments");
    private static final Pattern COMMENT_ONE = Pattern.compile("/boards/(\\d{1,9})/comments/(\\d{1,9})");
    private static final Pattern LIKE = Pattern.compile("/boards/(\\d{1,9})/like");
    private static final Pattern NOTI_READ = Pattern.compile("/notifications/(\\d{1,9})/read");
    /** 댓글 최대 길이 (웹 댓글 입력칸 maxlength와 같음) */
    static final int COMMENT_MAX = 1000;

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        res.setCharacterEncoding("UTF-8");
        res.setContentType("application/json; charset=UTF-8");
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");

        String path = req.getPathInfo() == null ? "/" : req.getPathInfo();
        if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
        try {
            write(res, 200, ok(route(req, path)));
        } catch (ApiException e) {
            write(res, e.status, fail(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            write(res, 500, fail("서버 오류가 발생했습니다. 잠시 후 다시 시도해 주세요."));
        }
    }

    private Object route(HttpServletRequest req, String path) {
        String method = req.getMethod();
        Matcher m;
        switch (path) {
            case "/auth/login":
                require(method, "POST");
                return login(req);
            case "/auth/logout":
                require(method, "POST");
                return logout(req);
            case "/me":
                require(method, "GET");
                return me(req);
            case "/push/token":
                require(method, "POST");
                return pushToken(req);
            case "/home":
                require(method, "GET");
                return home(req);
            case "/boards":
                require(method, "GET");
                return boards(req);
            case "/auth/web-session":
                require(method, "POST");
                return webSession(req);
            case "/notifications":
                require(method, "GET");
                return notifications(req);
            case "/notifications/read-all":
                require(method, "POST");
                return readAllNotifications(req);
            case "/app/version":
                require(method, "GET");
                return appVersion();
            default:
                break;
        }
        if ((m = DETAIL.matcher(path)).matches()) {
            int num = Integer.parseInt(m.group(1));
            if ("DELETE".equalsIgnoreCase(method)) return deletePost(req, num);
            require(method, "GET");
            return detail(req, num);
        }
        if ((m = COMMENTS.matcher(path)).matches()) {
            int num = Integer.parseInt(m.group(1));
            if ("POST".equalsIgnoreCase(method)) return writeComment(req, num);
            require(method, "GET");
            return comments(req, num);
        }
        if ((m = COMMENT_ONE.matcher(path)).matches()) {
            require(method, "DELETE");
            return deleteComment(req, Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
        }
        if ((m = LIKE.matcher(path)).matches()) {
            require(method, "POST");
            return like(req, Integer.parseInt(m.group(1)));
        }
        if ((m = NOTI_READ.matcher(path)).matches()) {
            require(method, "POST");
            return readNotification(req, Integer.parseInt(m.group(1)));
        }
        throw new ApiException(404, "없는 API 주소입니다.");
    }

    // ---------- 로그인 ----------

    /** POST /api/auth/login */
    private Object login(HttpServletRequest req) {
        String id = req.getParameter("id");
        String password = req.getParameter("password");
        if (id != null) id = id.trim();
        if (id == null || id.isEmpty() || password == null || password.isEmpty()) {
            throw new ApiException(400, "아이디와 비밀번호를 입력해 주세요.");
        }
        if (id.length() > 50 || password.length() > 200) {
            throw new ApiException(400, "아이디 또는 비밀번호가 올바르지 않습니다.");
        }

        // 웹 로그인과 같은 시도 제한 (아이디별·IP별)
        int locked = LoginLimiter.lockedMinutes(req, id);
        if (locked > 0) throw new ApiException(429, "로그인 실패가 너무 많아요. " + locked + "분 뒤에 다시 시도해 주세요.");

        MemberDAO dao = MemberDAO.getInstance();
        int check = dao.userCheck(id, password);
        if (check != 1) {
            int left = LoginLimiter.fail(req, id);
            if (left == 0) throw new ApiException(429, "로그인 실패가 너무 많아요. 잠시 뒤에 다시 시도해 주세요.");
            // 아이디가 없는지 비밀번호가 틀렸는지는 알려 주지 않는다 (아이디 존재 여부 노출 방지)
            throw new ApiException(401, "아이디 또는 비밀번호가 올바르지 않습니다.");
        }
        LoginLimiter.success(req, id);

        MemberVO member = dao.getMember(id);
        if (member == null) throw new ApiException(500, "회원 정보를 불러오지 못했습니다.");
        if (member.isSuspended()) throw new ApiException(403, suspendedMessage(member));

        String device = req.getParameter("device");
        if (device != null) {
            device = device.trim();
            if (device.isEmpty()) device = null;
            else if (device.length() > 100) device = device.substring(0, 100);
        }
        String token = AppTokenDAO.getInstance().issue(member.getId(), device);
        if (token == null) throw new ApiException(500, "로그인 처리 중 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("expiresInDays", AppTokenDAO.VALID_MS / (24L * 60 * 60 * 1000));
        data.put("member", memberView(member, req));
        return data;
    }

    /** POST /api/auth/logout */
    private Object logout(HttpServletRequest req) {
        String token = bearer(req);
        if (token == null) throw new ApiException(401, "로그인이 필요합니다.");
        AppTokenDAO.getInstance().revoke(token);
        return null;
    }

    /** GET /api/me (unreadCount: 안 읽은 알림 수) */
    private Object me(HttpServletRequest req) {
        MemberVO member = requireUser(req);
        Map<String, Object> data = memberView(member, req);
        data.put("unreadCount", NotificationDAO.getInstance().getUnreadCount(member.getId()));
        return data;
    }

    /**
     * POST /api/auth/web-session  next=/freeboard/writeForm.jsp (선택)
     * 앱 안 WebView가 열 주소를 돌려준다. 그 주소를 열면 웹에도 로그인된 상태가 된다 (60초 안에 한 번만)
     */
    private Object webSession(HttpServletRequest req) {
        MemberVO member = requireUser(req);
        String next = AppSessionServlet.safeNext(req.getParameter("next"));
        String code = WebSessionCodes.issue(member.getId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", req.getContextPath() + "/app/session?code=" + code
                + "&next=" + java.net.URLEncoder.encode(next, java.nio.charset.StandardCharsets.UTF_8));
        data.put("expiresInSeconds", WebSessionCodes.VALID_MS / 1000);
        return data;
    }

    /** POST /api/push/token  token=FCM 기기 토큰 (빈 값이면 이 기기 푸시 끄기) */
    private Object pushToken(HttpServletRequest req) {
        requireUser(req);
        String push = req.getParameter("token");
        if (push != null) push = push.trim();
        if (push != null && (push.isEmpty() || push.length() > 255 || !push.matches("[A-Za-z0-9:_\\-]+"))) {
            if (!push.isEmpty()) throw new ApiException(400, "잘못된 푸시 토큰입니다.");
            push = null;
        }
        AppTokenDAO.getInstance().setPushToken(bearer(req), push);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("push", push != null);
        return data;
    }

    // ---------- 알림 ----------

    /** GET /api/notifications?page=1 */
    private Object notifications(HttpServletRequest req) {
        MemberVO member = requireUser(req);
        int page = 1;
        try {
            page = Math.max(1, Math.min(1000, Integer.parseInt(req.getParameter("page"))));
        } catch (Exception ignore) {
        }
        NotificationDAO dao = NotificationDAO.getInstance();
        int total = dao.getCount(member.getId(), null);
        int start = (page - 1) * PAGE_SIZE;
        List<Map<String, Object>> items = new ArrayList<>();
        for (NotificationVO n : dao.getList(member.getId(), start, PAGE_SIZE)) {
            items.add(ApiView.notification(n, req.getContextPath()));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("page", page);
        data.put("pageSize", PAGE_SIZE);
        data.put("total", total);
        data.put("hasNext", start + PAGE_SIZE < total);
        data.put("unreadCount", dao.getUnreadCount(member.getId()));
        data.put("items", items);
        return data;
    }

    /** POST /api/notifications/{num}/read */
    private Object readNotification(HttpServletRequest req, int notiNum) {
        MemberVO member = requireUser(req);
        NotificationDAO dao = NotificationDAO.getInstance();
        if (dao.get(notiNum, member.getId()) == null) throw new ApiException(404, "알림을 찾을 수 없습니다.");
        dao.markRead(notiNum, member.getId());
        return unread(dao, member);
    }

    /** POST /api/notifications/read-all */
    private Object readAllNotifications(HttpServletRequest req) {
        MemberVO member = requireUser(req);
        NotificationDAO dao = NotificationDAO.getInstance();
        dao.markAllRead(member.getId());
        return unread(dao, member);
    }

    private static Map<String, Object> unread(NotificationDAO dao, MemberVO member) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("unreadCount", dao.getUnreadCount(member.getId()));
        return data;
    }

    // ---------- GET /api/app/version ----------

    private Object appVersion() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("latestVersionCode", AppVersion.LATEST_CODE);
        data.put("latestVersionName", AppVersion.LATEST_NAME);
        data.put("minVersionCode", AppVersion.MIN_CODE);
        data.put("downloadUrl", AppVersion.DOWNLOAD_URL);
        data.put("notes", AppVersion.NOTES);
        return data;
    }

    // ---------- GET /api/home ----------

    private Object home(HttpServletRequest req) {
        String ctx = req.getContextPath();
        BoardDAO dao = BoardDAO.getInstance();

        Map<String, Object> latest = new LinkedHashMap<>();
        for (String board : new String[] { "TIP", "FREE", "QNA", "RECIPE" }) {
            latest.put(board, summaries(dao.getArticles(0, 3, board), board, ctx));
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("memberCount", MemberDAO.getInstance().getMemberCount());
        stats.put("todayVisitorCount", VisitDAO.getInstance().getTodayVisitorCount());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("notices", summaries(dao.getNotices(0, 3, "ALL"), ApiView.NOTICE, ctx));
        data.put("latest", latest);
        data.put("hot", summaries(dao.getArticles(0, 5, "BEST"), null, ctx));
        data.put("hotWindowHours", BoardDAO.HOT_WINDOW_HOURS);
        data.put("stats", stats);
        data.put("welcomePostNum", SiteInfo.WELCOME_POST_NUM);
        return data;
    }

    // ---------- GET /api/boards ----------

    private Object boards(HttpServletRequest req) {
        String board = upper(req.getParameter("board"), "ALL");
        if (!BOARDS.contains(board)) throw new ApiException(400, "board 값이 올바르지 않습니다.");

        String keyword = req.getParameter("keyword");
        keyword = keyword == null ? null : keyword.trim();
        if (keyword != null && keyword.isEmpty()) keyword = null;
        if (keyword != null && keyword.length() > 50) throw new ApiException(400, "검색어는 50자까지 입력할 수 있습니다.");

        int page = 1;
        String p = req.getParameter("page");
        if (p != null) {
            if (!p.matches("\\d{1,6}")) throw new ApiException(400, "page 값이 올바르지 않습니다.");
            page = Math.max(1, Integer.parseInt(p));
        }
        int start = (page - 1) * PAGE_SIZE;

        BoardDAO dao = BoardDAO.getInstance();
        String ctx = req.getContextPath();
        int total;
        List<BoardVO> list;
        String tab = null;
        if (ApiView.NOTICE.equals(board)) {
            tab = upper(req.getParameter("tab"), "ALL");
            if (!"ALL".equals(tab) && !"EVENT".equals(tab)) throw new ApiException(400, "tab 값이 올바르지 않습니다.");
            total = dao.getNoticeCount(tab, keyword);
            list = total > start ? dao.getNotices(start, PAGE_SIZE, tab, keyword) : null;
        } else {
            // 웹 목록(freeboard/list.jsp)과 같은 범위: 전체·인기는 자유게시판 묶음 안에서
            String query = "ALL".equals(board) ? "FREE_ALL" : "BEST".equals(board) ? "FREE_BEST" : board;
            total = dao.getArticleCount(query, keyword);
            list = total > start ? dao.getArticles(start, PAGE_SIZE, query, keyword) : null;
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("board", board);
        if (tab != null) data.put("tab", tab);
        data.put("keyword", keyword);
        data.put("page", page);
        data.put("pageSize", PAGE_SIZE);
        data.put("total", total);
        data.put("hasNext", start + PAGE_SIZE < total);
        data.put("items", summaries(list, ApiView.NOTICE.equals(board) ? ApiView.NOTICE : null, ctx));
        return data;
    }

    // ---------- GET /api/boards/{num} ----------

    private Object detail(HttpServletRequest req, int num) {
        MemberVO me = optionalUser(req);
        String myId = me == null ? null : me.getId();

        BoardDAO dao = BoardDAO.getInstance();
        BoardVO article = dao.getBoardDetail(num);
        if (article == null) throw new ApiException(404, "존재하지 않는 게시글입니다.");

        // 조회수: 앱에서 연 경우만 센다. 인기글 집계(BOARD_VIEW_LOG)는 웹처럼 본인 글은 빼고 기록
        String ua = req.getHeader("User-Agent");
        if (ua != null && ua.startsWith(APP_UA)) {
            dao.updateReadcount(num);
            article.setReadcount(article.getReadcount() + 1);
            if (myId == null || !myId.equals(article.getWriterId())) {
                dao.logView(num, myId != null ? "u:" + myId : "a:" + ClientIp.get(req));
            }
        }

        List<BoardFileVO> files = BoardFileDAO.getInstance().getFiles(num);
        int commentCount = CommentDAO.getInstance().getComments(num).size();
        boolean liked = myId != null && dao.hasUserLiked(num, myId);
        Map<String, Object> data = ApiView.detail(article, files, commentCount, liked, req.getContextPath());
        // 수정·삭제 버튼: 글쓴이 본인 또는 관리자 (공지는 관리자만) - 웹의 updateForm/deletePro와 같은 규칙
        boolean canEdit = canEdit(me, article);
        data.put("canEdit", canEdit);
        if (canEdit) {
            String dir = ApiView.NOTICE.equals(article.getCategory()) ? "/noticeboard" : "/freeboard";
            data.put("editPath", req.getContextPath() + dir + "/updateForm.jsp?num=" + num);
        }
        return data;
    }

    /** 글쓴이 본인 또는 관리자. 공지는 관리자만 */
    private static boolean canEdit(MemberVO me, BoardVO article) {
        if (me == null) return false;
        if ("ADMIN".equals(me.getRole())) return true;
        if (ApiView.NOTICE.equals(article.getCategory())) return false;
        return me.getId().equals(article.getWriterId());
    }

    // ---------- DELETE /api/boards/{num} ----------

    /** 글 삭제 (freeboard/deletePro.jsp와 같은 처리: 첨부파일 실제 파일 지우고 글 삭제) */
    private Object deletePost(HttpServletRequest req, int num) {
        MemberVO me = requireUser(req);
        BoardDAO dao = BoardDAO.getInstance();
        BoardVO article = dao.getBoardDetail(num);
        if (article == null) throw new ApiException(404, "존재하지 않는 게시글입니다.");
        if (!canEdit(me, article)) throw new ApiException(403, "삭제 권한이 없습니다.");

        java.io.File uploadDir = util.UploadDir.root(getServletContext());
        for (BoardFileVO f : BoardFileDAO.getInstance().getFiles(num)) {
            java.io.File physical = new java.io.File(uploadDir, f.getSavedName());
            if (physical.exists()) physical.delete();
        }
        dao.deleteArticle(num);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("deleted", true);
        data.put("boardNum", num);
        return data;
    }

    // ---------- GET /api/boards/{num}/comments ----------

    private Object comments(HttpServletRequest req, int num) {
        MemberVO me = optionalUser(req);
        String myId = me == null ? null : me.getId();
        if (BoardDAO.getInstance().getBoardDetail(num) == null) throw new ApiException(404, "존재하지 않는 게시글입니다.");
        List<Map<String, Object>> items = new ArrayList<>();
        for (CommentVO c : CommentDAO.getInstance().getComments(num)) items.add(ApiView.comment(c, myId));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("boardNum", num);
        data.put("items", items);
        return data;
    }

    // ---------- POST /api/boards/{num}/comments ----------

    /** 웹 commentWritePro.jsp와 같다: 금칙어 검사(관리자 제외) 후 저장. 글쓴이 알림은 CommentDAO가 만든다 */
    private Object writeComment(HttpServletRequest req, int num) {
        MemberVO me = requireUser(req);
        String content = req.getParameter("content");
        content = content == null ? "" : content.trim();
        if (content.isEmpty()) throw new ApiException(400, "댓글 내용을 입력해 주세요.");
        if (content.length() > COMMENT_MAX) throw new ApiException(400, "댓글은 " + COMMENT_MAX + "자까지 쓸 수 있습니다.");
        if (BoardDAO.getInstance().getBoardDetail(num) == null) throw new ApiException(404, "존재하지 않는 게시글입니다.");

        if (!"ADMIN".equals(me.getRole())) {
            String badWord = filter.WordFilter.find(content);
            if (badWord != null) throw new ApiException(400, filter.WordFilter.message(badWord));
        }

        CommentVO comment = new CommentVO();
        comment.setBoardNum(num);
        comment.setWriter(me.getNickname() != null ? me.getNickname() : me.getId());
        comment.setWriterId(me.getId());
        comment.setWriterNickname(me.getNickname());
        comment.setContent(content);
        CommentDAO.getInstance().insertComment(comment);
        return comments(req, num);
    }

    // ---------- DELETE /api/boards/{num}/comments/{commentNum} ----------

    private Object deleteComment(HttpServletRequest req, int num, int commentNum) {
        MemberVO me = requireUser(req);
        boolean deleted = CommentDAO.getInstance()
                .deleteComment(commentNum, num, me.getId(), "ADMIN".equals(me.getRole()));
        if (!deleted) throw new ApiException(403, "삭제 권한이 없거나 이미 삭제된 댓글입니다.");
        return comments(req, num);
    }

    // ---------- POST /api/boards/{num}/like ----------

    private Object like(HttpServletRequest req, int num) {
        MemberVO me = requireUser(req);
        BoardDAO dao = BoardDAO.getInstance();
        if (dao.getBoardDetail(num) == null) throw new ApiException(404, "존재하지 않는 게시글입니다.");
        boolean liked = dao.toggleLike(num, me.getId());
        BoardVO after = dao.getBoardDetail(num);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("boardNum", num);
        data.put("liked", liked);
        data.put("likeCount", after == null ? 0 : after.getLikeCount());
        return data;
    }

    // ---------- 로그인 확인 ----------

    /** Authorization: Bearer 토큰 → 회원. 토큰이 없으면 null, 있는데 쓸 수 없으면 401/403 */
    private MemberVO optionalUser(HttpServletRequest req) {
        String token = bearer(req);
        if (token == null) return null;

        AppTokenDAO tokens = AppTokenDAO.getInstance();
        AppTokenDAO.Row row = tokens.find(token);
        if (row == null) throw new ApiException(401, "로그인이 만료되었습니다. 다시 로그인해 주세요.");

        MemberVO member = MemberDAO.getInstance().getMember(row.memberId);
        // 탈퇴한 회원, 또는 토큰을 받은 뒤 비밀번호를 바꾼 경우 → 이 토큰은 더 이상 쓸 수 없음
        boolean pwChanged = member != null && member.getPwChangedAt() != null
                && member.getPwChangedAt().getTime() > row.createdAt;
        if (member == null || pwChanged) {
            tokens.revoke(token);
            throw new ApiException(401, "로그인이 만료되었습니다. 다시 로그인해 주세요.");
        }
        if (member.isSuspended()) throw new ApiException(403, suspendedMessage(member));
        return member;
    }

    private MemberVO requireUser(HttpServletRequest req) {
        MemberVO member = optionalUser(req);
        if (member == null) throw new ApiException(401, "로그인이 필요합니다.");
        return member;
    }

    private static String bearer(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        if (h == null || !h.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        String t = h.substring(7).trim();
        return t.isEmpty() ? null : t;
    }

    private Map<String, Object> memberView(MemberVO member, HttpServletRequest req) {
        ProfileVO profile = ProfileDAO.getInstance().get(member.getId());
        Boolean agreed = ConsentDAO.getInstance().hasAgreed(member.getId(), SiteInfo.POLICY_VERSION);
        boolean needsConsent = Boolean.FALSE.equals(agreed);   // 확인 실패(null)면 막지 않음 (웹 ConsentFilter와 같음)
        return ApiView.member(member, profile == null ? null : profile.getProfileImg(), needsConsent, req.getContextPath());
    }

    private static String suspendedMessage(MemberVO member) {
        String reason = member.getSuspendReason() == null || member.getSuspendReason().isEmpty()
                ? "운영정책 위반" : member.getSuspendReason();
        return "이용이 정지된 계정입니다. 정지 기간: " + member.getSuspendUntilText() + ", 사유: " + reason;
    }

    // ---------- 공통 ----------

    private static List<Map<String, Object>> summaries(List<BoardVO> list, String board, String ctx) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (list != null) for (BoardVO vo : list) out.add(ApiView.summary(vo, board, ctx));
        return out;
    }

    private static String upper(String v, String def) {
        return v == null || v.trim().isEmpty() ? def : v.trim().toUpperCase();
    }

    private static void require(String method, String expected) {
        if (!expected.equalsIgnoreCase(method)) throw new ApiException(405, "허용되지 않는 요청 방식입니다.");
    }

    private static Map<String, Object> ok(Object data) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", true);
        m.put("data", data);
        return m;
    }

    private static Map<String, Object> fail(String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", false);
        m.put("error", message);
        return m;
    }

    private static void write(HttpServletResponse res, int status, Object body) throws IOException {
        res.setStatus(status);
        res.getWriter().write(Json.write(body));
    }

    /** 상태 코드와 사용자에게 보여 줄 메시지를 담는 API 오류 */
    static class ApiException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int status;
        ApiException(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
