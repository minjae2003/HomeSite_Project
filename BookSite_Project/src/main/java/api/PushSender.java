package api;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Firebase Cloud Messaging(FCM) HTTP v1 으로 푸시를 보낸다. 외부 라이브러리 없이 JDK만 사용.
 *
 * 서비스 계정 키 파일(firebase-service-account.json)을 아래 순서로 찾는다. 없으면 푸시는 꺼진 상태로 동작.
 *   1) 시스템 속성 jachiclass.firebase.credentials
 *   2) 환경 변수 FIREBASE_CREDENTIALS
 *   3) {Tomcat}/conf/firebase-service-account.json          ← 실제 서버 (/opt/tomcat/conf)
 *   4) {사용자 홈}/.jachiclass/firebase-service-account.json  ← 내 PC (C:/Users/user/.jachiclass)
 * 이 파일은 비밀번호와 같다: GitHub·WAR 안에 절대 넣지 않는다.
 */
final class PushSender {

    /** 보내기 결과 */
    enum Result { SENT, INVALID_TOKEN, FAILED }

    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private final String projectId, clientEmail, tokenUri;
    private final PrivateKey privateKey;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private String accessToken;
    private long accessTokenExpiresAt;

    private PushSender(String projectId, String clientEmail, String tokenUri, PrivateKey privateKey) {
        this.projectId = projectId;
        this.clientEmail = clientEmail;
        this.tokenUri = tokenUri;
        this.privateKey = privateKey;
    }

    String projectId() { return projectId; }

    /** 키 파일을 찾아 읽는다. 없거나 잘못됐으면 null */
    static PushSender load() {
        Path file = findCredentials();
        if (file == null) return null;
        try {
            String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            String projectId = jsonString(json, "project_id");
            String email = jsonString(json, "client_email");
            String pem = jsonString(json, "private_key");
            String tokenUri = jsonString(json, "token_uri");
            if (projectId == null || email == null || pem == null) {
                System.err.println("[push] 서비스 계정 파일 형식이 맞지 않습니다: " + file);
                return null;
            }
            if (tokenUri == null) tokenUri = "https://oauth2.googleapis.com/token";
            String base64 = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "").replaceAll("\\s", "");
            PrivateKey key = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
            System.out.println("[push] 푸시 사용 (Firebase 프로젝트: " + projectId + ")");
            return new PushSender(projectId, email, tokenUri, key);
        } catch (Exception e) {
            System.err.println("[push] 서비스 계정 파일을 읽지 못했습니다: " + e);
            return null;
        }
    }

    private static Path findCredentials() {
        List<String> candidates = new ArrayList<>();
        candidates.add(System.getProperty("jachiclass.firebase.credentials"));
        candidates.add(System.getenv("FIREBASE_CREDENTIALS"));
        String base = System.getProperty("catalina.base");
        if (base != null) candidates.add(base + "/conf/firebase-service-account.json");
        candidates.add(System.getProperty("user.home") + "/.jachiclass/firebase-service-account.json");
        for (String c : candidates) {
            if (c == null || c.isEmpty()) continue;
            Path p = Paths.get(c);
            if (Files.isRegularFile(p) && Files.isReadable(p)) return p;
        }
        return null;
    }

    /**
     * 기기 하나에 데이터 메시지를 보낸다 (앱이 받아서 알림을 직접 그린다).
     * INVALID_TOKEN: 앱이 지워졌거나 토큰이 바뀐 기기 → DB에서 지워야 함
     */
    Result send(String deviceToken, Map<String, String> data) {
        try {
            Map<String, Object> android = new LinkedHashMap<>();
            android.put("priority", "HIGH");
            android.put("ttl", "86400s");   // 하루 안에 못 받으면 버림
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("token", deviceToken);
            message.put("data", data);
            message.put("android", android);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("message", message);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://fcm.googleapis.com/v1/projects/" + projectId + "/messages:send"))
                    .timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + accessToken())
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(util.Json.write(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            int code = res.statusCode();
            if (code == 200) return Result.SENT;
            String text = res.body() == null ? "" : res.body();
            if (code == 404 || text.contains("UNREGISTERED")
                    || (code == 400 && text.contains("registration token"))) {
                return Result.INVALID_TOKEN;
            }
            if (code == 401) accessToken = null;   // 다음에 새로 받기
            System.err.println("[push] 보내기 실패 " + code + ": " + text);
            return Result.FAILED;
        } catch (Exception e) {
            System.err.println("[push] 보내기 실패: " + e);
            return Result.FAILED;
        }
    }

    /** Google OAuth 접근 토큰 (1시간짜리, 만료 1분 전까지 다시 씀) */
    private synchronized String accessToken() throws Exception {
        long now = System.currentTimeMillis();
        if (accessToken != null && now < accessTokenExpiresAt - 60_000) return accessToken;

        long iat = now / 1000;
        String header = b64url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}");
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("iss", clientEmail);
        claims.put("scope", SCOPE);
        claims.put("aud", tokenUri);
        claims.put("iat", iat);
        claims.put("exp", iat + 3600);
        String unsigned = header + "." + b64url(util.Json.write(claims));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privateKey);
        sig.update(unsigned.getBytes(StandardCharsets.US_ASCII));
        String jwt = unsigned + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(sig.sign());

        String form = "grant_type=" + URLEncoder.encode("urn:ietf:params:oauth:grant-type:jwt-bearer", StandardCharsets.UTF_8)
                + "&assertion=" + jwt;
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(tokenUri))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        String token = jsonString(res.body(), "access_token");
        if (res.statusCode() != 200 || token == null) {
            throw new IllegalStateException("Google 인증 실패 " + res.statusCode() + ": " + res.body());
        }
        long expiresIn = 3600;
        Matcher m = Pattern.compile("\"expires_in\"\\s*:\\s*(\\d+)").matcher(res.body());
        if (m.find()) expiresIn = Long.parseLong(m.group(1));
        accessToken = token;
        accessTokenExpiresAt = now + expiresIn * 1000;
        return token;
    }

    private static String b64url(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    /** JSON에서 문자열 값 하나 꺼내기 (서비스 계정 파일·인증 응답처럼 단순한 JSON용, 긴 값도 안전하게 한 글자씩 읽음) */
    static String jsonString(String json, String key) {
        if (json == null) return null;
        String needle = "\"" + key + "\"";
        int k = json.indexOf(needle);
        while (k >= 0) {
            int i = k + needle.length();
            while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
            if (i < json.length() && json.charAt(i) == ':') {
                i++;
                while (i < json.length() && Character.isWhitespace(json.charAt(i))) i++;
                if (i >= json.length() || json.charAt(i) != '"') return null;
                StringBuilder sb = new StringBuilder();
                for (i++; i < json.length(); i++) {
                    char c = json.charAt(i);
                    if (c == '"') return sb.toString();
                    if (c != '\\' || i + 1 >= json.length()) {
                        sb.append(c);
                        continue;
                    }
                    char n = json.charAt(++i);
                    switch (n) {
                        case 'n': sb.append('\n'); break;
                        case 't': sb.append('\t'); break;
                        case 'r': sb.append('\r'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'u':
                            if (i + 4 < json.length()) {
                                sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                                i += 4;
                            }
                            break;
                        default: sb.append(n);
                    }
                }
                return null;
            }
            k = json.indexOf(needle, k + 1);
        }
        return null;
    }
}
