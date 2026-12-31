package api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;

/**
 * 앱 로그인 토큰 (APP_TOKEN 테이블).
 * - 토큰 원본은 앱에만 주고 DB에는 SHA-256 값만 저장 (DB가 유출돼도 로그인 토큰을 만들 수 없음)
 * - 30일 동안 쓰지 않으면 만료. 쓸 때마다 만료일이 뒤로 밀린다 (DB 쓰기를 줄이려고 1시간에 한 번만 갱신)
 * - 회원당 최근에 쓴 기기 5개까지만 유지
 * - 시각은 서버 시간대와 상관없게 Java 밀리초(epoch)로 저장
 */
public class AppTokenDAO {
    public static final long VALID_MS = 30L * 24 * 60 * 60 * 1000;
    private static final long TOUCH_MS = 60L * 60 * 1000;
    private static final int MAX_DEVICES = 5;

    private static final AppTokenDAO instance = new AppTokenDAO();
    private static final SecureRandom RANDOM = new SecureRandom();

    public static AppTokenDAO getInstance() { return instance; }
    private AppTokenDAO() {}

    private Connection getConnection() throws Exception {
        Context initCtx = new InitialContext();
        Context envCtx = (Context) initCtx.lookup("java:comp/env");
        DataSource ds = (DataSource) envCtx.lookup("jdbc/homesiteproject");
        return ds.getConnection();
    }

    /** 토큰 한 줄 */
    public static final class Row {
        public final String memberId;
        public final long createdAt;
        Row(String memberId, long createdAt) {
            this.memberId = memberId;
            this.createdAt = createdAt;
        }
    }

    /** 새 토큰을 발급하고 원본을 돌려준다. 실패하면 null */
    public String issue(String memberId, String deviceName) {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        long now = System.currentTimeMillis();
        try (Connection conn = getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO APP_TOKEN (token_hash, member_id, device_name, created_at, last_used, expires_at) VALUES (?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, hash(token));
                ps.setString(2, memberId);
                ps.setString(3, deviceName);
                ps.setLong(4, now);
                ps.setLong(5, now);
                ps.setLong(6, now + VALID_MS);
                ps.executeUpdate();
            }
            // 기기 수 제한: 최근에 쓴 5개만 남김 + 만료된 토큰 정리
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM APP_TOKEN WHERE member_id = ? AND token_hash NOT IN ("
                  + " SELECT token_hash FROM (SELECT token_hash FROM APP_TOKEN WHERE member_id = ? ORDER BY last_used DESC LIMIT " + MAX_DEVICES + ") k)")) {
                ps.setString(1, memberId);
                ps.setString(2, memberId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM APP_TOKEN WHERE expires_at < ? LIMIT 1000")) {
                ps.setLong(1, now);
                ps.executeUpdate();
            }
            return token;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 유효한 토큰이면 그 줄, 아니면 null. 쓸 때마다 만료일을 30일 뒤로 민다 */
    public Row find(String token) {
        if (!wellFormed(token)) return null;
        long now = System.currentTimeMillis();
        try (Connection conn = getConnection()) {
            String h = hash(token);
            Row row = null;
            long lastUsed = 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT member_id, created_at, last_used FROM APP_TOKEN WHERE token_hash = ? AND expires_at > ?")) {
                ps.setString(1, h);
                ps.setLong(2, now);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        row = new Row(rs.getString(1), rs.getLong(2));
                        lastUsed = rs.getLong(3);
                    }
                }
            }
            if (row != null && now - lastUsed > TOUCH_MS) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE APP_TOKEN SET last_used = ?, expires_at = ? WHERE token_hash = ?")) {
                    ps.setLong(1, now);
                    ps.setLong(2, now + VALID_MS);
                    ps.setString(3, h);
                    ps.executeUpdate();
                }
            }
            return row;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** 이 토큰 하나를 폐기 (로그아웃) */
    public void revoke(String token) {
        if (!wellFormed(token)) return;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM APP_TOKEN WHERE token_hash = ?")) {
            ps.setString(1, hash(token));
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** 회원의 모든 앱 로그인을 끊는다 (비밀번호 변경·탈퇴·정지 때) */
    public void revokeAll(String memberId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM APP_TOKEN WHERE member_id = ?")) {
            ps.setString(1, memberId);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 이 앱 로그인(토큰)에 푸시 받을 기기 주소(FCM 토큰)를 붙인다. pushToken이 null이면 푸시 끄기.
     * 같은 기기 주소가 다른 로그인에 남아 있으면 먼저 지운다 (한 기기 = 한 계정에게만 푸시)
     */
    public void setPushToken(String token, String pushToken) {
        if (!wellFormed(token)) return;
        try (Connection conn = getConnection()) {
            if (pushToken != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE APP_TOKEN SET push_token = NULL WHERE push_token = ? AND token_hash <> ?")) {
                    ps.setString(1, pushToken);
                    ps.setString(2, hash(token));
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("UPDATE APP_TOKEN SET push_token = ? WHERE token_hash = ?")) {
                ps.setString(1, pushToken);
                ps.setString(2, hash(token));
                ps.executeUpdate();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static boolean wellFormed(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    static String hash(String token) throws Exception {
        byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
