package api;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 앱 로그인 → 앱 안 웹 화면(글쓰기 등) 로그인으로 넘겨줄 때 쓰는 일회용 코드.
 * - 앱이 토큰으로 코드를 받고(POST /api/auth/web-session), WebView가 /app/session?code= 로 열면 웹 세션이 만들어진다
 * - 60초 안에 한 번만 쓸 수 있다. 서버 메모리에만 두므로 Tomcat을 다시 켜면 사라진다 (60초짜리라 문제없음)
 * - 토큰 자체를 주소에 넣지 않으려고 따로 둔다 (주소는 접속 기록에 남을 수 있음)
 */
public final class WebSessionCodes {
    static final long VALID_MS = 60_000L;
    private static final int MAX_CODES = 5000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Entry> CODES = new ConcurrentHashMap<>();

    private WebSessionCodes() {}

    private static final class Entry {
        final String memberId;
        final long expiresAt;
        Entry(String memberId, long expiresAt) {
            this.memberId = memberId;
            this.expiresAt = expiresAt;
        }
    }

    /** 새 코드 발급 */
    public static String issue(String memberId) {
        cleanup();
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        CODES.put(code, new Entry(memberId, System.currentTimeMillis() + VALID_MS));
        return code;
    }

    /** 코드를 쓰고 없앤다. 맞는 코드면 회원 아이디, 아니면 null */
    public static String consume(String code) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{43}")) return null;
        Entry e = CODES.remove(code);
        if (e == null || e.expiresAt < System.currentTimeMillis()) return null;
        return e.memberId;
    }

    private static void cleanup() {
        long now = System.currentTimeMillis();
        for (Iterator<Entry> it = CODES.values().iterator(); it.hasNext(); ) {
            if (it.next().expiresAt < now) it.remove();
        }
        if (CODES.size() > MAX_CODES) CODES.clear();   // 비정상적으로 많이 쌓이면 비운다
    }
}
