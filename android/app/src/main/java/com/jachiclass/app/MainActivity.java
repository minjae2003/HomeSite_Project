package com.jachiclass.app;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.AppVersionInfo;
import com.jachiclass.app.data.model.Member;
import com.jachiclass.app.data.model.UnreadCount;
import com.jachiclass.app.push.Push;
import com.jachiclass.app.push.PushService;
import com.jachiclass.app.ui.common.Boards;
import com.jachiclass.app.ui.post.PostActivity;
import com.jachiclass.app.ui.web.WebActivity;

/** 하단 탭 5개(홈·게시판·체크리스트·알림·마이)를 담는 첫 화면 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    /** Android 13+ 알림 권한 요청 (허락하면 바로 푸시 등록) */
    private final ActivityResultLauncher<String> notifyPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> Push.sync());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);   // 아래쪽은 하단 탭이 직접 처리
            return insets;
        });

        bottomNav = findViewById(R.id.bottomNav);
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.navHost);
        if (host != null) {
            NavController nav = host.getNavController();
            NavigationUI.setupWithNavController(bottomNav, nav);
        }

        if (savedInstanceState == null) {
            checkVersion();
            openFromPush(getIntent());
        }
        Push.sync();   // 로그인돼 있으면 이 기기를 푸시 받을 기기로 등록 (토큰이 바뀌었을 수도 있어서 매번)
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openFromPush(intent);   // 앱이 켜져 있을 때 알림을 누른 경우
    }

    @Override
    protected void onStart() {
        super.onStart();
        Push.onReceived = this::refreshMe;   // 앱이 보일 때 푸시가 오면 알림 숫자 갱신
    }

    @Override
    protected void onStop() {
        if (Push.onReceived != null) Push.onReceived = null;
        super.onStop();
    }

    /** 푸시 알림을 눌러서 들어온 경우: 읽음 처리 + 해당 글(또는 문의 화면) 열기 */
    private void openFromPush(Intent intent) {
        if (intent == null || !intent.hasExtra(PushService.EXTRA_NOTI_NUM)) return;
        int notiNum = intent.getIntExtra(PushService.EXTRA_NOTI_NUM, 0);
        int boardNum = intent.getIntExtra(PushService.EXTRA_BOARD_NUM, 0);
        String webPath = intent.getStringExtra(PushService.EXTRA_WEB_PATH);
        intent.removeExtra(PushService.EXTRA_NOTI_NUM);   // 화면 회전 등으로 다시 열리지 않게

        if (notiNum > 0 && Session.isLoggedIn()) {
            ApiClient.api().readNotification(notiNum).enqueue(new ApiCallback<UnreadCount>() {
                @Override
                public void onSuccess(UnreadCount data) {
                    if (data != null && !isFinishing()) setUnread(data.unreadCount);
                }

                @Override
                public void onError(String message, int httpCode) {
                }
            });
        }
        if (webPath != null && !webPath.isEmpty()) {
            WebActivity.open(this, getString(R.string.noti_inquiry), ApiClient.page(webPath));
        } else if (boardNum > 0) {
            PostActivity.open(this, boardNum);
        }
    }

    /** 로그인한 뒤 한 번만: 알림 권한 묻기 (Android 13+) */
    private void askNotifyPermissionOnce() {
        if (android.os.Build.VERSION.SDK_INT < 33 || !Session.isLoggedIn() || Push.canNotify(this)) return;
        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        if (prefs.getBoolean("askedNotify", false)) return;
        prefs.edit().putBoolean("askedNotify", true).apply();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.push_permission_title)
                .setMessage(R.string.push_permission_message)
                .setPositiveButton(R.string.push_permission_ok,
                        (d, w) -> notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS))
                .setNegativeButton(R.string.push_permission_later, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshMe();   // 다른 화면에서 돌아올 때마다 로그인 상태·안 읽은 알림 수를 새로 받는다
        askNotifyPermissionOnce();
    }

    /** 저장된 로그인이 아직 유효한지 확인하고 닉네임·안 읽은 알림 수를 새로 받는다 (만료면 ApiCallback이 로그아웃 처리) */
    private void refreshMe() {
        if (!Session.isLoggedIn()) {
            setUnread(0);
            return;
        }
        ApiClient.api().me().enqueue(new ApiCallback<Member>() {
            @Override
            public void onSuccess(Member data) {
                if (isFinishing() || isDestroyed()) return;
                Session.update(data);
                setUnread(data != null && data.unreadCount != null ? data.unreadCount : 0);
            }

            @Override
            public void onError(String message, int httpCode) {
                // 네트워크 오류는 무시 (다음에 다시 확인)
            }
        });
    }

    /** 홈의 "더보기" 등에서 게시판 탭으로 이동 */
    public void showBoard(String boardCode) {
        Boards.pending = boardCode;
        bottomNav.setSelectedItemId(R.id.nav_board);
    }

    public void showTab(int menuId) {
        bottomNav.setSelectedItemId(menuId);
    }

    /** 하단 탭 알림 아이콘의 숫자 (0이면 숨김) */
    public void setUnread(int count) {
        if (bottomNav == null) return;
        if (count <= 0) {
            bottomNav.removeBadge(R.id.nav_noti);
            return;
        }
        BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_noti);
        badge.setBackgroundColor(getColor(R.color.brand));
        badge.setBadgeTextColor(getColor(R.color.white));
        badge.setMaxNumber(99);   // 100개부터 99+
        badge.setNumber(count);
        badge.setVisible(true);
    }

    // ---------- 앱 버전 확인 ----------

    /**
     * 앱을 켤 때 서버에 최신 버전을 묻는다.
     * - 지금 버전이 최소 지원 버전보다 낮으면: 업데이트 안내 (닫으면 앱 종료)
     * - 새 버전이 있으면: 버전마다 한 번만 안내
     */
    private void checkVersion() {
        ApiClient.api().appVersion().enqueue(new ApiCallback<AppVersionInfo>() {
            @Override
            public void onSuccess(AppVersionInfo v) {
                if (v == null || isFinishing() || isDestroyed()) return;
                int mine = BuildConfig.VERSION_CODE;
                if (mine < v.minVersionCode) {
                    showUpdate(v, true);
                } else if (mine < v.latestVersionCode) {
                    SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
                    if (prefs.getInt("updateShownFor", 0) == v.latestVersionCode) return;
                    prefs.edit().putInt("updateShownFor", v.latestVersionCode).apply();
                    showUpdate(v, false);
                }
            }

            @Override
            public void onError(String message, int httpCode) {
                // 확인 못 하면 그냥 넘어간다
            }
        });
    }

    private void showUpdate(AppVersionInfo v, boolean required) {
        String name = v.latestVersionName == null ? "" : v.latestVersionName;
        MaterialAlertDialogBuilder b = new MaterialAlertDialogBuilder(this)
                .setTitle(required ? R.string.update_required_title : R.string.update_title)
                .setMessage(required ? getString(R.string.update_required_message, name)
                        : getString(R.string.update_message, name, v.notes == null ? "" : v.notes))
                .setCancelable(!required);
        if (v.downloadUrl != null && !v.downloadUrl.isEmpty()) {
            b.setPositiveButton(R.string.update_download, (d, w) -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(v.downloadUrl)));
                } catch (ActivityNotFoundException ignore) {
                }
                if (required) finish();
            });
        }
        if (required) b.setNegativeButton(R.string.update_close, (d, w) -> finish());
        else b.setNegativeButton(R.string.update_later, null);
        b.show();
    }
}
