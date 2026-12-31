package api;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import javax.sql.DataSource;

import notification.NotificationVO;

/**
 * 새 알림을 앱 푸시로 보낸다.
 *
 * 기존 알림 코드(NotificationDAO)는 그대로 두고, 10초마다 NOTIFICATION 테이블에 새로 생긴 알림을 찾아서
 * 그 회원이 앱에서 푸시를 켜 둔 기기(APP_TOKEN.push_token)로 보낸다.
 * → 웹에서 단 댓글·앱에서 단 댓글·공지·문의 답변 모두 같은 방식으로 푸시가 간다.
 *
 * - Tomcat이 켜질 때의 마지막 알림 번호부터 시작 (예전 알림을 한꺼번에 보내지 않음)
 * - 서비스 계정 키 파일이 없으면 아무것도 하지 않음 (PushSender 참고)
 * - 앱이 지워진 기기는 FCM이 알려 주면 push_token을 지운다
 *
 * 추가로 1시간마다 쓸모없어진 앱 로그인(APP_TOKEN)을 지운다 (개인정보처리방침 3. 보유 기간):
 *   만료된 것, 탈퇴한 회원의 것, 비밀번호를 바꾸기 전에 만들어진 것
 * 이 정리는 푸시 키 파일이 없어도 항상 돈다.
 */
@WebListener
public class PushDispatcher implements ServletContextListener {

    private static final long INTERVAL_SECONDS = 10;
    /** 한 번에 보내는 최대 개수 (공지처럼 전체 회원 알림이 몰릴 때 대비) */
    private static final int MAX_PER_ROUND = 2000;
    private static final long CLEANUP_MINUTES = 60;

    private ScheduledExecutorService scheduler;
    private PushSender sender;
    private String contextPath = "";
    private long lastNotiNum = -1;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        contextPath = sce.getServletContext().getContextPath();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "push-dispatcher");
            t.setDaemon(true);
            return t;
        });
        // 앱 로그인 정리: 켜고 1분 뒤, 그다음 1시간마다
        scheduler.scheduleWithFixedDelay(this::cleanupTokens, 1, CLEANUP_MINUTES, TimeUnit.MINUTES);

        sender = PushSender.load();
        if (sender == null) {
            System.out.println("[push] 서비스 계정 파일이 없어 푸시를 보내지 않습니다 (알림 목록은 그대로 동작)");
            return;
        }
        scheduler.scheduleWithFixedDelay(this::round, INTERVAL_SECONDS, INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    /** 만료·탈퇴·비밀번호 변경으로 더는 쓸 수 없는 앱 로그인을 지운다 */
    void cleanupTokens() {
        String sql = "DELETE t FROM APP_TOKEN t LEFT JOIN MEMBER m ON m.id = t.member_id COLLATE utf8mb4_unicode_ci "
                + "WHERE t.expires_at < ? OR m.id IS NULL "
                + "OR (m.pw_changed_at IS NOT NULL AND UNIX_TIMESTAMP(m.pw_changed_at) * 1000 > t.created_at)";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, System.currentTimeMillis());
            int n = ps.executeUpdate();
            if (n > 0) System.out.println("[app-token] 쓸 수 없는 앱 로그인 " + n + "개 정리");
        } catch (Throwable e) {
            System.err.println("[app-token] 정리 중 오류: " + e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) scheduler.shutdownNow();
    }

    private Connection getConnection() throws Exception {
        Context initCtx = new InitialContext();
        Context envCtx = (Context) initCtx.lookup("java:comp/env");
        DataSource ds = (DataSource) envCtx.lookup("jdbc/homesiteproject");
        return ds.getConnection();
    }

    /** 푸시 한 건 */
    private static final class Target {
        String tokenHash, pushToken;
        NotificationVO noti;
    }

    /** 10초마다: 새 알림 찾기 → 보내기 */
    void round() {
        try {
            List<Target> targets = new ArrayList<>();
            try (Connection conn = getConnection()) {
                long max = maxNotiNum(conn);
                if (lastNotiNum < 0) {          // 처음: 지금까지의 알림은 건너뜀
                    lastNotiNum = max;
                    return;
                }
                if (max <= lastNotiNum) return;
                String sql = "SELECT n.noti_num, n.receiver_id, n.type, n.actor_id, n.actor_nickname, n.board_num, "
                        + "n.board_subject, n.preview, t.token_hash, t.push_token "
                        + "FROM NOTIFICATION n JOIN APP_TOKEN t ON t.member_id = n.receiver_id COLLATE utf8mb4_unicode_ci "
                        + "WHERE n.noti_num > ? AND n.noti_num <= ? AND t.push_token IS NOT NULL AND t.expires_at > ? "
                        + "ORDER BY n.noti_num LIMIT " + MAX_PER_ROUND;
                // COLLATE: 두 테이블의 문자 정렬 방식이 달라도 비교되도록 (서버에서 실제로 겪은 문제)
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setLong(1, lastNotiNum);
                    ps.setLong(2, max);
                    ps.setLong(3, System.currentTimeMillis());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) targets.add(toTarget(rs));
                    }
                }
                lastNotiNum = max;
            }
            for (Target t : targets) send(t);
        } catch (Throwable e) {
            // 예약 작업은 예외가 나면 멈추므로 여기서 모두 잡는다
            System.err.println("[push] 처리 중 오류: " + e);
        }
    }

    private static long maxNotiNum(Connection conn) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(MAX(noti_num), 0) FROM NOTIFICATION");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    private static Target toTarget(ResultSet rs) throws Exception {
        NotificationVO n = new NotificationVO();
        n.setNotiNum(rs.getInt("noti_num"));
        n.setReceiverId(rs.getString("receiver_id"));
        n.setType(rs.getString("type"));
        n.setActorId(rs.getString("actor_id"));
        n.setActorNickname(rs.getString("actor_nickname"));
        n.setBoardNum(rs.getInt("board_num"));
        n.setBoardSubject(rs.getString("board_subject"));
        n.setPreview(rs.getString("preview"));
        n.setBoardType("POST");   // 방금 생긴 알림이라 글이 있다고 본다 (지워졌으면 앱이 열 때 안내)
        Target t = new Target();
        t.noti = n;
        t.tokenHash = rs.getString("token_hash");
        t.pushToken = rs.getString("push_token");
        return t;
    }

    private void send(Target t) {
        // 알림 문장은 앱 알림 목록과 똑같이 만든다
        Map<String, Object> view = ApiView.notification(t.noti, contextPath);
        Map<String, String> data = new LinkedHashMap<>();
        data.put("notiNum", String.valueOf(t.noti.getNotiNum()));
        data.put("type", String.valueOf(view.get("type")));
        data.put("title", String.valueOf(view.get("title")));
        if (view.get("preview") != null) data.put("body", String.valueOf(view.get("preview")));
        if (view.get("boardNum") != null) data.put("boardNum", String.valueOf(view.get("boardNum")));
        if (view.get("webPath") != null) data.put("webPath", String.valueOf(view.get("webPath")));

        PushSender.Result r = sender.send(t.pushToken, data);
        if (r == PushSender.Result.INVALID_TOKEN) clearPushToken(t.tokenHash);
    }

    private void clearPushToken(String tokenHash) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE APP_TOKEN SET push_token = NULL WHERE token_hash = ?")) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        } catch (Exception e) {
            System.err.println("[push] 토큰 정리 실패: " + e);
        }
    }
}
