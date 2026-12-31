package com.jachiclass.app.ui.common;

import android.net.Uri;
import android.webkit.WebView;

import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.ApiResponse;
import com.jachiclass.app.data.model.WebSession;

import java.util.Collections;

import retrofit2.Call;

/**
 * 앱 안 WebView에서 웹사이트를 "앱 화면처럼" 보이게 한다.
 * - 사이트 상단 메뉴(#siteHeader)와 하단 정보(.site-footer)를 숨긴다 (앱에는 하단 탭이 따로 있으므로)
 * - 서버(JSP)는 바꾸지 않는다. 앱이 페이지를 열 때 스타일 한 줄을 넣는 방식
 */
public final class AppWeb {
    private AppWeb() {}

    private static final String CSS =
            "#siteHeader,.site-footer,.notif-panel{display:none!important}"
            + "html{scroll-padding-top:0!important}";

    private static final String JS =
            "(function(){if(document.getElementById('jcAppStyle'))return;"
            + "var s=document.createElement('style');s.id='jcAppStyle';"
            + "s.textContent='" + CSS + "';"
            + "(document.head||document.documentElement).appendChild(s);})();";

    /** WebView를 만든 직후 한 번 부른다. 페이지가 그려지기 전에 스타일이 들어가 깜빡임이 없다 */
    public static void install(WebView w) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(w, JS, Collections.singleton(ApiClient.origin()));
        }
    }

    /** DOCUMENT_START_SCRIPT를 지원하지 않는 기기용 (onPageFinished에서 부른다). 여러 번 불러도 안전 */
    public static void apply(WebView w) {
        w.evaluateJavascript(JS, null);
    }

    /** 웹 게시판 글 보기 주소면 글 번호, 아니면 -1 */
    public static int postNum(Uri uri) {
        String path = uri.getPath();
        if (path == null || !path.endsWith("/content.jsp")) return -1;
        try {
            return Integer.parseInt(uri.getQueryParameter("num"));
        } catch (Exception e) {
            return -1;
        }
    }

    /** 웹 게시판 목록·메인 주소인지 (글쓰기를 마치거나 취소하면 이리로 간다) */
    public static boolean isListOrMain(Uri uri) {
        String path = uri.getPath();
        if (path == null) return false;
        return path.endsWith("/list.jsp") || path.endsWith("/main/index.jsp") || path.endsWith("/main/");
    }

    /** 응답이 왔을 때 WebView가 아직 화면에 있는지 */
    public interface Alive {
        boolean alive();
    }

    /**
     * 웹 페이지를 연다. 앱에 로그인돼 있으면 웹에도 로그인된 상태로 연다.
     * (서버에서 60초짜리 일회용 주소를 받아 그 주소로 열면, 서버가 웹 세션을 만들고 page로 보내 준다)
     * 로그인 안 했거나 실패하면 그냥 연다.
     * @param page BASE_URL 기준 경로 (예: "freeboard/writeForm.jsp")
     * @return 취소할 수 있는 요청 (바로 열었으면 null)
     */
    public static Call<?> loadWithLogin(WebView w, String page, Alive alive) {
        String plain = ApiClient.web(page);
        if (!Session.isLoggedIn() || page.startsWith("http://") || page.startsWith("https://")) {
            w.loadUrl(plain);
            return null;
        }
        String next = page.startsWith("/") ? page : "/" + page;
        Call<ApiResponse<WebSession>> call = ApiClient.api().webSession(next);
        call.enqueue(new ApiCallback<WebSession>() {
            @Override
            public void onSuccess(WebSession data) {
                if (!alive.alive()) return;
                String url = data == null ? null : ApiClient.absolute(data.url);
                w.loadUrl(url != null ? url : plain);
            }

            @Override
            public void onError(String message, int httpCode) {
                if (alive.alive()) w.loadUrl(plain);
            }
        });
        return call;
    }
}
