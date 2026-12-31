package com.jachiclass.app.ui.notify;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.jachiclass.app.MainActivity;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.NotificationItem;
import com.jachiclass.app.data.model.NotificationPage;
import com.jachiclass.app.data.model.UnreadCount;
import com.jachiclass.app.ui.common.BaseFragment;
import com.jachiclass.app.ui.login.LoginActivity;
import com.jachiclass.app.ui.post.PostActivity;
import com.jachiclass.app.ui.web.WebActivity;

/**
 * 알림 탭: 내 글의 댓글·추천, 새 공지, 문의 답변 알림.
 * - 누르면 읽음 처리하고 해당 글(앱 화면) 또는 문의(웹 화면)를 연다
 * - 당겨서 새로고침, 끝까지 내리면 다음 20개
 * - 안 읽은 수는 하단 탭 알림 아이콘에 숫자로 표시 (MainActivity)
 */
public class NotificationsFragment extends BaseFragment implements Session.Listener {

    private SwipeRefreshLayout swipe;
    private RecyclerView list;
    private View emptyBox, loginButton, readAll;
    private TextView message;
    private NotificationAdapter adapter;

    private int page;
    private boolean hasNext, loading;
    /** 마지막으로 불러올 때 로그인 상태 */
    private Boolean loadedLoggedIn;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notifications, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        swipe = v.findViewById(R.id.swipe);
        list = v.findViewById(R.id.list);
        emptyBox = v.findViewById(R.id.emptyBox);
        message = v.findViewById(R.id.message);
        loginButton = v.findViewById(R.id.loginButton);
        readAll = v.findViewById(R.id.readAll);

        loginButton.setOnClickListener(x -> LoginActivity.open(requireContext()));
        readAll.setOnClickListener(x -> readAll());
        swipe.setColorSchemeResources(R.color.brand);
        swipe.setOnRefreshListener(this::reload);

        adapter = new NotificationAdapter(this::open);
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        list.setLayoutManager(lm);
        list.setAdapter(adapter);
        list.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && hasNext && !loading && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 5) {
                    loadMore();
                }
            }
        });
        loadedLoggedIn = null;
    }

    @Override
    public void onStart() {
        super.onStart();
        Session.addListener(this);
    }

    @Override
    public void onStop() {
        Session.removeListener(this);
        super.onStop();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 탭에 들어올 때마다 새로 받는다 (다른 화면에서 새 알림이 생겼을 수 있음)
        reload();
    }

    @Override
    public void onSessionChanged() {
        if (alive() && (loadedLoggedIn == null || loadedLoggedIn != Session.isLoggedIn())) reload();
    }

    private void reload() {
        loadedLoggedIn = Session.isLoggedIn();
        if (!Session.isLoggedIn()) {
            swipe.setRefreshing(false);
            adapter.set(null);
            readAll.setVisibility(View.GONE);
            showEmpty(getString(R.string.noti_need_login), true);
            return;
        }
        loading = true;
        if (adapter.isEmpty()) swipe.setRefreshing(true);
        track(ApiClient.api().notifications(1)).enqueue(new ApiCallback<NotificationPage>() {
            @Override
            public void onSuccess(NotificationPage data) {
                if (!alive()) return;
                loading = false;
                swipe.setRefreshing(false);
                page = 1;
                hasNext = data != null && data.hasNext;
                adapter.set(data == null ? null : data.items);
                int unread = data == null ? 0 : data.unreadCount;
                readAll.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
                setBadge(unread);
                if (adapter.isEmpty()) showEmpty(getString(R.string.noti_empty), false);
                else emptyBox.setVisibility(View.GONE);
            }

            @Override
            public void onError(String msg, int httpCode) {
                if (!alive()) return;
                loading = false;
                swipe.setRefreshing(false);
                if (!Session.isLoggedIn()) {
                    reload();   // 로그인이 만료된 경우
                    return;
                }
                if (adapter.isEmpty()) showEmpty(msg, false);
                else Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMore() {
        loading = true;
        adapter.setLoadingMore(true);
        int next = page + 1;
        track(ApiClient.api().notifications(next)).enqueue(new ApiCallback<NotificationPage>() {
            @Override
            public void onSuccess(NotificationPage data) {
                if (!alive()) return;
                loading = false;
                adapter.setLoadingMore(false);
                page = next;
                hasNext = data != null && data.hasNext;
                if (data != null) adapter.add(data.items);
            }

            @Override
            public void onError(String msg, int httpCode) {
                if (!alive()) return;
                loading = false;
                adapter.setLoadingMore(false);
            }
        });
    }

    /** 알림을 누름: 읽음 처리 + 해당 화면 열기 */
    private void open(NotificationItem n) {
        if (!n.read) {
            n.read = true;
            adapter.changed(n);
            track(ApiClient.api().readNotification(n.notiNum)).enqueue(new ApiCallback<UnreadCount>() {
                @Override
                public void onSuccess(UnreadCount data) {
                    if (!alive() || data == null) return;
                    setBadge(data.unreadCount);
                    readAll.setVisibility(data.unreadCount > 0 ? View.VISIBLE : View.GONE);
                }

                @Override
                public void onError(String msg, int httpCode) {
                }
            });
        }
        if (n.webPath != null) {
            // 문의 알림: 앱에 화면이 없어 웹 화면으로 (사이트 기준 경로 → BASE_URL 기준 경로)
            WebActivity.open(requireContext(), getString(R.string.noti_inquiry), ApiClient.page(n.webPath));
        } else if (n.postDeleted || n.boardNum <= 0) {
            Toast.makeText(requireContext(), R.string.noti_post_deleted, Toast.LENGTH_SHORT).show();
        } else {
            PostActivity.open(requireContext(), n.boardNum);
        }
    }

    private void readAll() {
        adapter.markAllRead();
        readAll.setVisibility(View.GONE);
        setBadge(0);
        track(ApiClient.api().readAllNotifications()).enqueue(new ApiCallback<UnreadCount>() {
            @Override
            public void onSuccess(UnreadCount data) {
            }

            @Override
            public void onError(String msg, int httpCode) {
                if (alive()) Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEmpty(String text, boolean showLogin) {
        message.setText(text);
        loginButton.setVisibility(showLogin ? View.VISIBLE : View.GONE);
        emptyBox.setVisibility(View.VISIBLE);
    }

    private void setBadge(int unread) {
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).setUnread(unread);
    }
}
