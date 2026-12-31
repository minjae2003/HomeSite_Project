package com.jachiclass.app.ui.my;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jachiclass.app.BuildConfig;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.auth.TokenStore;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.Member;
import com.jachiclass.app.ui.common.BaseFragment;
import com.jachiclass.app.ui.common.Ui;
import com.jachiclass.app.ui.login.LoginActivity;
import com.jachiclass.app.ui.web.WebActivity;

/**
 * 마이: 프로필, 관리자 메뉴(관리자만), 약관·정책, 웹사이트 열기, 앱 버전, 로그아웃
 * 관리자 메뉴는 웹 관리자 화면을 앱 안에서 연다 (앱 로그인으로 웹에도 로그인된 상태)
 */
public class MyFragment extends BaseFragment implements Session.Listener {

    private View loggedOutBox, loggedInBox, logoutButton, adminSection;
    private TextView nickname, accountInfo, roleBadge;
    private ImageView avatar;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        loggedOutBox = v.findViewById(R.id.loggedOutBox);
        loggedInBox = v.findViewById(R.id.loggedInBox);
        logoutButton = v.findViewById(R.id.logoutButton);
        nickname = v.findViewById(R.id.nickname);
        accountInfo = v.findViewById(R.id.accountInfo);
        roleBadge = v.findViewById(R.id.roleBadge);
        avatar = v.findViewById(R.id.avatar);
        adminSection = v.findViewById(R.id.adminSection);

        v.findViewById(R.id.loginButton).setOnClickListener(x -> LoginActivity.open(requireContext()));
        // 관리자 메뉴 (웹 admin 화면과 같은 기능)
        v.findViewById(R.id.rowAdminMembers).setOnClickListener(x -> web(R.string.admin_members_title, "admin/members.jsp"));
        v.findViewById(R.id.rowAdminInquiries).setOnClickListener(x -> web(R.string.admin_inquiries_title, "admin/inquiries.jsp"));
        v.findViewById(R.id.rowAdminWords).setOnClickListener(x -> web(R.string.admin_words_title, "admin/bannedWords.jsp"));
        // 공지 쓰기: 다 쓰면 앱의 글 보기 화면으로 넘어간다
        v.findViewById(R.id.rowAdminNotice).setOnClickListener(x ->
                WebActivity.openForm(requireContext(), getString(R.string.admin_notice_title), "noticeboard/writeForm.jsp"));
        v.findViewById(R.id.rowTerms).setOnClickListener(x -> web(R.string.menu_terms, "policy/terms.jsp"));
        v.findViewById(R.id.rowPrivacy).setOnClickListener(x -> web(R.string.menu_privacy, "policy/privacy.jsp"));
        v.findViewById(R.id.rowRules).setOnClickListener(x -> web(R.string.menu_rules, "policy/rules.jsp"));
        // 웹사이트 전체는 휴대폰 브라우저로 연다 (앱 안 WebView는 사이트 메뉴를 숨기므로)
        v.findViewById(R.id.rowSite).setOnClickListener(x -> {
            try {
                startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse(com.jachiclass.app.data.ApiClient.web("main/index.jsp"))));
            } catch (android.content.ActivityNotFoundException e) {
                android.widget.Toast.makeText(requireContext(), R.string.no_browser, android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        ((TextView) v.findViewById(R.id.rowVersion)).setText(getString(R.string.menu_version, BuildConfig.VERSION_NAME));
        logoutButton.setOnClickListener(x -> confirmLogout());
    }

    @Override
    public void onStart() {
        super.onStart();
        Session.addListener(this);
        render();
    }

    @Override
    public void onStop() {
        Session.removeListener(this);
        super.onStop();
    }

    @Override
    public void onSessionChanged() {
        if (alive()) render();
    }

    private void render() {
        Member m = Session.isLoggedIn() ? Session.member() : null;
        loggedOutBox.setVisibility(m == null ? View.VISIBLE : View.GONE);
        loggedInBox.setVisibility(m == null ? View.GONE : View.VISIBLE);
        logoutButton.setVisibility(m == null ? View.GONE : View.VISIBLE);
        adminSection.setVisibility(m != null && m.isAdmin() ? View.VISIBLE : View.GONE);
        if (m == null) return;
        nickname.setText(m.nickname);
        accountInfo.setText(getString(R.string.my_account, m.id));
        roleBadge.setVisibility(m.isAdmin() ? View.VISIBLE : View.GONE);
        Ui.avatar(avatar, m.profileUrl);
    }

    private void web(int titleRes, String page) {
        WebActivity.open(requireContext(), getString(titleRes), page);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.logout_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.logout, (d, w) -> logout())
                .show();
    }

    /** 서버의 이 기기 토큰을 폐기하고 앱 로그인도 지운다 (서버 응답과 상관없이 앱에서는 로그아웃) */
    private void logout() {
        String token = TokenStore.token();
        if (token != null) ApiClient.api().logout("Bearer " + token).enqueue(new ApiCallback<Object>() {
            @Override
            public void onSuccess(Object data) { }

            @Override
            public void onError(String message, int httpCode) { }
        });
        Session.logoutLocal();
        Toast.makeText(requireContext(), R.string.logout_done, Toast.LENGTH_SHORT).show();
    }
}
