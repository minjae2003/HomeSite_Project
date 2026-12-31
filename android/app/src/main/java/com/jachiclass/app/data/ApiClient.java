package com.jachiclass.app.data;

import android.content.Context;
import android.net.Uri;
import android.os.Build;

import com.jachiclass.app.BuildConfig;
import com.jachiclass.app.auth.TokenStore;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * 서버 연결 하나를 앱 전체가 같이 쓴다.
 * - 모든 요청에 User-Agent "JachiclassApp/버전" (서버는 이 값일 때만 조회수를 센다)
 * - 로그인했으면 Authorization: Bearer 토큰 자동 첨부
 * - debug 빌드에서만 요청 주소·응답 코드를 Logcat에 출력 (토큰·본문은 출력하지 않음)
 */
public final class ApiClient {
    private static ApiService service;
    private static String origin;   // 예: http://localhost:8080 , https://jachiclass.com
    private static String host;
    private static String userAgent;

    private ApiClient() {}

    public static void init(Context context) {
        Uri base = Uri.parse(BuildConfig.BASE_URL);
        origin = base.getScheme() + "://" + base.getEncodedAuthority();
        host = base.getHost();
        userAgent = "JachiclassApp/" + BuildConfig.VERSION_NAME + " (Android " + Build.VERSION.RELEASE + ")";

        OkHttpClient.Builder http = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request.Builder b = chain.request().newBuilder()
                            .header("User-Agent", userAgent)
                            .header("Accept", "application/json");
                    String token = TokenStore.token();
                    if (token != null) b.header("Authorization", "Bearer " + token);
                    return chain.proceed(b.build());
                });
        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor log = new HttpLoggingInterceptor();
            log.setLevel(HttpLoggingInterceptor.Level.BASIC);
            http.addInterceptor(log);
        }

        service = new Retrofit.Builder()
                .baseUrl(BuildConfig.BASE_URL)
                .client(http.build())
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }

    public static ApiService api() { return service; }

    /** 서버가 준 사이트 기준 경로(/HomeSite_Project/uploads/a.png)를 전체 주소로 */
    public static String absolute(String path) {
        if (path == null || path.isEmpty()) return null;
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        return origin + (path.startsWith("/") ? path : "/" + path);
    }

    /** 서버가 준 사이트 기준 경로(/HomeSite_Project/support/a.jsp)를 BASE_URL 기준 경로(support/a.jsp)로 */
    public static String page(String sitePath) {
        String abs = absolute(sitePath);
        if (abs != null && abs.startsWith(BuildConfig.BASE_URL)) return abs.substring(BuildConfig.BASE_URL.length());
        return abs;
    }

    /** 웹 페이지 주소. page는 BASE_URL 기준 (예: "policy/terms.jsp") */
    public static String web(String page) {
        if (page.startsWith("http://") || page.startsWith("https://")) return page;
        return BuildConfig.BASE_URL + (page.startsWith("/") ? page.substring(1) : page);
    }

    /** 이 호스트의 주소만 앱 안 WebView에서 연다 */
    public static boolean isOurHost(Uri uri) {
        return uri != null && host != null && host.equalsIgnoreCase(uri.getHost());
    }

    public static String origin() { return origin; }

    public static String userAgent() { return userAgent; }
}
