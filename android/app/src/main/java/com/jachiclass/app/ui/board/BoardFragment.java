package com.jachiclass.app.ui.board;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.divider.MaterialDividerItemDecoration;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.ApiResponse;
import com.jachiclass.app.data.model.BoardPage;
import com.jachiclass.app.ui.common.BaseFragment;
import com.jachiclass.app.ui.common.Boards;
import com.jachiclass.app.ui.common.Ui;
import com.jachiclass.app.ui.post.PostActivity;
import com.jachiclass.app.ui.web.WebActivity;

import retrofit2.Call;

/**
 * 게시판
 * - 맨 위 탭: [일반 게시판 | 공지사항]
 * - 일반 게시판 칩: 전체·인기·꿀팁·자유·질문·레시피 / 공지사항 칩: 전체 공지·이벤트
 * - 검색, 당겨서 새로고침, 끝까지 내리면 다음 장
 * - 탭을 바꿨다 돌아와도 그 탭에서 마지막으로 고른 칩이 유지된다
 */
public class BoardFragment extends BaseFragment {

    private static final String S_GENERAL = "general", S_NOTICE = "notice", S_SECTION = "section", S_KEYWORD = "keyword";
    private static final int SECTION_GENERAL = 0, SECTION_NOTICE = 1;

    private TabLayout sectionTabs;
    private View generalScroll, noticeScroll;
    private ChipGroup chips, noticeChips;
    private EditText searchInput;
    private SwipeRefreshLayout swipe;
    private TextView emptyText;
    private ExtendedFloatingActionButton writeFab;
    private PostAdapter adapter;

    private int section = SECTION_GENERAL;
    private String generalTag = "ALL";  // 일반 게시판에서 고른 칩 (ALL, BEST, TIP, FREE, QNA, RECIPE)
    private String noticeTag = "NOTICE"; // 공지사항에서 고른 칩 (NOTICE, EVENT)
    private String chipTag = "ALL";     // 지금 보여 주는 칩
    private String keyword;
    private int page;
    private boolean hasNext = true, loading;
    private Call<?> current;
    private boolean suppressChip;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            generalTag = savedInstanceState.getString(S_GENERAL, "ALL");
            noticeTag = savedInstanceState.getString(S_NOTICE, "NOTICE");
            section = savedInstanceState.getInt(S_SECTION, SECTION_GENERAL);
            keyword = savedInstanceState.getString(S_KEYWORD);
        }
        chipTag = section == SECTION_NOTICE ? noticeTag : generalTag;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(S_GENERAL, generalTag);
        out.putString(S_NOTICE, noticeTag);
        out.putInt(S_SECTION, section);
        out.putString(S_KEYWORD, keyword);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_board, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        sectionTabs = v.findViewById(R.id.sectionTabs);
        generalScroll = v.findViewById(R.id.generalScroll);
        noticeScroll = v.findViewById(R.id.noticeScroll);
        chips = v.findViewById(R.id.boardChips);
        noticeChips = v.findViewById(R.id.noticeChips);
        searchInput = v.findViewById(R.id.searchInput);
        swipe = v.findViewById(R.id.swipe);
        emptyText = v.findViewById(R.id.emptyText);
        writeFab = v.findViewById(R.id.writeFab);
        RecyclerView list = v.findViewById(R.id.list);

        adapter = new PostAdapter(p -> PostActivity.open(requireContext(), p.num));
        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        list.setLayoutManager(lm);
        list.setAdapter(adapter);
        MaterialDividerItemDecoration div = new MaterialDividerItemDecoration(requireContext(), LinearLayoutManager.VERTICAL);
        div.setDividerColor(ContextCompat.getColor(requireContext(), R.color.divider));
        div.setDividerInsetStart(Ui.dp(requireContext(), 16));
        div.setDividerInsetEnd(Ui.dp(requireContext(), 16));
        div.setLastItemDecorated(false);
        list.addItemDecoration(div);
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0) return;
                if (lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 5) loadMore();
            }
        });

        swipe.setColorSchemeColors(ContextCompat.getColor(requireContext(), R.color.brand));
        swipe.setOnRefreshListener(this::reload);

        if (keyword != null) searchInput.setText(keyword);
        searchInput.setOnEditorActionListener((tv, actionId, event) -> {
            boolean enter = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH || enter) {
                String k = tv.getText().toString().trim();
                keyword = k.isEmpty() ? null : k;
                Ui.hideKeyboard(tv);
                reload();
                return true;
            }
            return false;
        });

        ChipGroup.OnCheckedStateChangeListener onChip = (group, ids) -> {
            if (suppressChip || ids.isEmpty()) return;
            Chip c = group.findViewById(ids.get(0));
            if (c != null && c.getTag() != null) {
                chipTag = c.getTag().toString();
                if (section == SECTION_NOTICE) noticeTag = chipTag;
                else generalTag = chipTag;
                reload();
            }
        };
        chips.setOnCheckedStateChangeListener(onChip);
        noticeChips.setOnCheckedStateChangeListener(onChip);

        sectionTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab t) {
                if (suppressChip) return;
                section = t.getPosition();
                chipTag = section == SECTION_NOTICE ? noticeTag : generalTag;
                keyword = null;            // 탭을 바꾸면 검색어는 지운다
                searchInput.setText("");
                showSection();
                checkChip(chipTag);
                reload();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab t) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab t) {
                // 같은 탭을 다시 누르면 맨 위로 + 새로고침
                reload();
            }
        });

        writeFab.setOnClickListener(x -> openWrite());

        String pending = Boards.pending;
        Boards.pending = null;
        if (pending != null) {
            applyPending(pending);
        }
        showSection();
        checkChip(chipTag);
        reload();
    }

    /** 홈의 "더보기"에서 넘어온 게시판 코드로 탭·칩을 맞춘다 (공지·이벤트면 공지사항 탭) */
    private void applyPending(String code) {
        if ("NOTICE".equals(code) || "EVENT".equals(code)) {
            section = SECTION_NOTICE;
            noticeTag = code;
        } else {
            section = SECTION_GENERAL;
            generalTag = code;
        }
        chipTag = code;
        keyword = null;
        searchInput.setText("");
    }

    /** 고른 탭에 맞는 칩 줄만 보이게 */
    private void showSection() {
        boolean notice = section == SECTION_NOTICE;
        generalScroll.setVisibility(notice ? View.GONE : View.VISIBLE);
        noticeScroll.setVisibility(notice ? View.VISIBLE : View.GONE);
        searchInput.setHint(notice ? R.string.board_search_notice_hint : R.string.board_search_hint);
        if (sectionTabs.getSelectedTabPosition() != section) {
            suppressChip = true;
            TabLayout.Tab t = sectionTabs.getTabAt(section);
            if (t != null) t.select();
            suppressChip = false;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 홈에서 "더보기"로 들어왔는데 이미 이 화면이 떠 있던 경우
        if (Boards.pending != null && chips != null) {
            String pending = Boards.pending;
            Boards.pending = null;
            applyPending(pending);
            showSection();
            checkChip(chipTag);
            reload();
        } else if (Boards.refresh && chips != null) {
            // 글쓰기를 마치고 돌아온 경우: 방금 쓴 글이 보이도록
            Boards.refresh = false;
            reload();
        }
        updateFab();
    }

    private void checkChip(String tag) {
        suppressChip = true;
        ChipGroup group = section == SECTION_NOTICE ? noticeChips : chips;
        View c = group.findViewWithTag(tag);
        if (c instanceof Chip) {
            ((Chip) c).setChecked(true);
            group.post(() -> {
                if (alive() && group.getParent() instanceof HorizontalScrollView) {
                    int x = Math.max(0, c.getLeft() - Ui.dp(requireContext(), 16));
                    ((HorizontalScrollView) group.getParent()).smoothScrollTo(x, 0);
                }
            });
        }
        suppressChip = false;
    }

    private String board() {
        return "EVENT".equals(chipTag) ? "NOTICE" : chipTag;
    }

    private String tab() {
        if ("EVENT".equals(chipTag)) return "EVENT";
        return "NOTICE".equals(chipTag) ? "ALL" : null;
    }

    private void reload() {
        if (current != null) current.cancel();
        loading = false;
        page = 0;
        hasNext = true;
        adapter.clear();
        String b = board();
        adapter.setShowBoard("ALL".equals(b) || "BEST".equals(b));
        emptyText.setVisibility(View.GONE);
        updateFab();
        loadMore();
    }

    private void loadMore() {
        if (loading || !hasNext) return;
        loading = true;
        if (page == 0) swipe.setRefreshing(true);
        else adapter.setLoading(true);

        Call<ApiResponse<BoardPage>> call =
                ApiClient.api().boards(board(), tab(), page + 1, keyword);
        current = track(call);
        call.enqueue(new ApiCallback<BoardPage>() {
            @Override
            public void onSuccess(BoardPage p) {
                if (!alive()) return;
                loading = false;
                swipe.setRefreshing(false);
                adapter.setLoading(false);
                page = p.page;
                hasNext = p.hasNext;
                adapter.addAll(p.items);
                if (adapter.postCount() == 0) {
                    emptyText.setText(keyword != null ? R.string.empty_search : R.string.empty_board);
                    emptyText.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message, int httpCode) {
                if (!alive()) return;
                loading = false;
                swipe.setRefreshing(false);
                adapter.setLoading(false);
                if (adapter.postCount() == 0) {
                    emptyText.setText(message);
                    emptyText.setVisibility(View.VISIBLE);
                } else {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    /** 공지·이벤트 게시판에서는 관리자만 글쓰기 버튼을 본다 */
    private void updateFab() {
        if (writeFab == null) return;
        boolean notice = "NOTICE".equals(board());
        writeFab.setVisibility(notice && !Session.isAdmin() ? View.GONE : View.VISIBLE);
    }

    /** 글쓰기는 기존 웹 에디터를 앱 안에서 연다 (사진·동영상 첨부, 이미지 검사 그대로) */
    private void openWrite() {
        if (!Session.isLoggedIn()) {
            android.widget.Toast.makeText(requireContext(), R.string.write_need_login, android.widget.Toast.LENGTH_SHORT).show();
            com.jachiclass.app.ui.login.LoginActivity.open(requireContext());
            return;
        }
        String page = "NOTICE".equals(board()) ? "noticeboard/writeForm.jsp" : "freeboard/writeForm.jsp";
        WebActivity.openForm(requireContext(), getString(R.string.write_title), page);
    }
}
