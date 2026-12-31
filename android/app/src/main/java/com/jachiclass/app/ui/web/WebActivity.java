package com.jachiclass.app.ui.web;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.jachiclass.app.R;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.ui.common.AppWeb;
import com.jachiclass.app.ui.common.Boards;
import com.jachiclass.app.ui.post.PostActivity;

/**
 * 기존 웹 화면을 앱 안에서 연다 (글쓰기, 회원가입, 약관 등).
 * - jachiclass.com(개발 중에는 localhost) 주소만 앱 안에서 열고, 다른 사이트는 외부 브라우저로
 * - 글쓰기의 사진·파일 첨부 버튼이 동작하도록 파일 선택 연결
 * - 뒤로 가기: 웹 안에서 먼저 뒤로, 더 갈 곳이 없으면 화면 닫기
 */
public class WebActivity extends AppCompatActivity {

    private static final String EXTRA_TITLE = "title", EXTRA_PAGE = "page", EXTRA_FORM = "form", EXTRA_EDIT = "editNum";

    /** page: BASE_URL 기준 경로(예: "policy/terms.jsp") 또는 전체 주소 */
    public static void open(Context ctx, String title, String page) {
        Intent i = new Intent(ctx, WebActivity.class);
        i.putExtra(EXTRA_TITLE, title);
        i.putExtra(EXTRA_PAGE, page);
        ctx.startActivity(i);
    }

    /**
     * 글쓰기·수정 화면용. 다 쓰고 나서 웹이 글 보기(content.jsp)로 넘어가면
     * 앱의 글 보기 화면으로 바꿔 열고, 목록(list.jsp)으로 가면(취소) 그냥 닫는다.
     */
    /** 글 수정 화면용. 저장하면 이 화면만 닫히고, 원래 글 화면이 새 내용을 다시 불러온다 */
    public static void openEdit(Context ctx, String title, String page, int num) {
        Intent i = new Intent(ctx, WebActivity.class);
        i.putExtra(EXTRA_TITLE, title);
        i.putExtra(EXTRA_PAGE, page);
        i.putExtra(EXTRA_FORM, true);
        i.putExtra(EXTRA_EDIT, num);
        ctx.startActivity(i);
    }

    public static void openForm(Context ctx, String title, String page) {
        Intent i = new Intent(ctx, WebActivity.class);
        i.putExtra(EXTRA_TITLE, title);
        i.putExtra(EXTRA_PAGE, page);
        i.putExtra(EXTRA_FORM, true);
        ctx.startActivity(i);
    }

    private WebView web;
    private ProgressBar progress;
    private ValueCallback<Uri[]> fileCallback;
    private boolean formMode, handedOff;
    private int editNum;
    private retrofit2.Call<?> pending;

    private final ActivityResultLauncher<Intent> filePicker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (fileCallback == null) return;
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result.getResultCode(), result.getData()));
                fileCallback = null;
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_web);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(getIntent().getStringExtra(EXTRA_TITLE));
        toolbar.setNavigationOnClickListener(v -> finish());

        formMode = getIntent().getBooleanExtra(EXTRA_FORM, false);
        editNum = getIntent().getIntExtra(EXTRA_EDIT, 0);
        progress = findViewById(R.id.progress);
        web = findViewById(R.id.web);
        setup(web);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (web.canGoBack()) web.goBack();
                else finish();
            }
        });

        if (savedInstanceState == null) {
            String page = getIntent().getStringExtra(EXTRA_PAGE);
            // 앱 로그인 상태를 웹에도 이어서 연다 (글쓰기 등)
            pending = AppWeb.loadWithLogin(web, page == null ? "main/index.jsp" : page,
                    () -> !isFinishing() && !isDestroyed());
        } else {
            web.restoreState(savedInstanceState);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        if (pending != null) pending.cancel();
        web.destroy();
        super.onDestroy();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setup(WebView w) {
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);          // 사이트 에디터·검사 스크립트에 필요 (우리 사이트에서만 엶)
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setUserAgentString(s.getUserAgentString() + " " + ApiClient.userAgent());
        AppWeb.install(w);   // 사이트 상단 메뉴·하단 정보 숨김

        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!request.isForMainFrame()) return false;
                if (handOff(uri)) return true;
                if (ApiClient.isOurHost(uri)) return false;   // 우리 사이트는 앱 안에서
                openExternal(uri);
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                // 글 등록 후 서버가 보내는 이동(redirect)은 위 메서드를 안 거칠 수 있어서 여기서도 확인
                if (handOff(Uri.parse(url))) {
                    view.stopLoading();
                    return;
                }
                super.onPageStarted(view, url, favicon);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                AppWeb.apply(view);   // 미리 넣는 방식을 지원하지 않는 기기 대비
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int p) {
                progress.setProgress(p);
                progress.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    filePicker.launch(params.createIntent());
                    return true;
                } catch (ActivityNotFoundException e) {
                    fileCallback = null;
                    Toast.makeText(WebActivity.this, R.string.no_file_app, Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });
        w.setDownloadListener((url, ua, disposition, mime, length) -> openExternal(Uri.parse(url)));
    }

    /**
     * 글쓰기 화면에서 웹 게시판 화면으로 넘어가려 하면 앱 화면으로 돌려보낸다.
     * - 글 보기(content.jsp?num=..) -> 앱의 글 보기 화면
     * - 목록·메인(list.jsp, index.jsp) -> 이 화면만 닫기 (취소 버튼 등)
     */
    private boolean handOff(Uri uri) {
        if (!formMode || !ApiClient.isOurHost(uri)) return false;
        if (handedOff) return true;
        int num = AppWeb.postNum(uri);
        if (num > 0 && num == editNum) {
            // 수정 저장 완료: 원래 글 화면으로 돌아가서 새로 불러오게
            handedOff = true;
            Boards.refresh = true;
            Boards.edited = num;
            finish();
            return true;
        }
        if (num > 0) {
            handedOff = true;
            Boards.refresh = true;
            PostActivity.open(this, num);
            finish();
            return true;
        }
        if (AppWeb.isListOrMain(uri)) {
            handedOff = true;
            Boards.refresh = true;
            finish();
            return true;
        }
        return false;
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
