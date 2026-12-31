package com.jachiclass.app.ui.checklist;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.ui.common.AppWeb;

/**
 * 자취 체크리스트: 1차는 웹 화면(main/checklist.jsp)을 그대로 보여 준다 (2차에 네이티브로).
 * 앱에 로그인돼 있으면 웹에도 로그인된 상태로 열어서 체크 저장이 된다.
 * 로그인·로그아웃을 하고 이 탭으로 돌아오면 다시 연다.
 */
public class ChecklistFragment extends Fragment {

    private WebView web;
    private OnBackPressedCallback back;
    private retrofit2.Call<?> pending;
    /** 마지막으로 열 때 로그인 상태 (바뀌면 다시 연다) */
    private boolean loadedLoggedIn;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_checklist, container, false);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        ProgressBar progress = v.findViewById(R.id.progress);
        web = v.findViewById(R.id.web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setUserAgentString(s.getUserAgentString() + " " + ApiClient.userAgent());
        AppWeb.install(web);   // 사이트 상단 메뉴·하단 정보 숨김

        back = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                if (web.canGoBack()) web.goBack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), back);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (ApiClient.isOurHost(uri)) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignore) {
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                AppWeb.apply(view);
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                back.setEnabled(view.canGoBack());
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int p) {
                progress.setProgress(p);
                progress.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }
        });

        if (savedInstanceState != null && web.restoreState(savedInstanceState) != null) {
            loadedLoggedIn = savedInstanceState.getBoolean("loadedLoggedIn");
            return;
        }
        load();
    }

    private void load() {
        if (pending != null) pending.cancel();
        loadedLoggedIn = Session.isLoggedIn();
        pending = AppWeb.loadWithLogin(web, "main/checklist.jsp", () -> web != null && isAdded());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (web != null && loadedLoggedIn != Session.isLoggedIn()) load();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
        out.putBoolean("loadedLoggedIn", loadedLoggedIn);
    }

    @Override
    public void onDestroyView() {
        if (pending != null) pending.cancel();
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroyView();
    }
}
