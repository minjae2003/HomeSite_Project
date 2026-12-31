package com.jachiclass.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.chip.ChipGroup;
import com.jachiclass.app.MainActivity;
import com.jachiclass.app.R;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.HomeData;
import com.jachiclass.app.data.model.PostSummary;
import com.jachiclass.app.ui.common.BaseFragment;
import com.jachiclass.app.ui.common.PostViews;
import com.jachiclass.app.ui.common.Ui;
import com.jachiclass.app.ui.post.PostActivity;

import java.util.List;

/** 홈: 오늘 방문자·회원 수, 처음 온 사람 안내, 필독 공지, 실시간 인기글, 게시판별 최신글 */
public class HomeFragment extends BaseFragment {

    private SwipeRefreshLayout swipe;
    private TextView statsText, hotSub, errorText;
    private LinearLayout noticeList, hotList, latestList;
    private ChipGroup latestChips;

    private HomeData data;
    private String latestBoard = "TIP";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        swipe = v.findViewById(R.id.swipe);
        statsText = v.findViewById(R.id.statsText);
        hotSub = v.findViewById(R.id.hotSub);
        errorText = v.findViewById(R.id.errorText);
        noticeList = v.findViewById(R.id.noticeList);
        hotList = v.findViewById(R.id.hotList);
        latestList = v.findViewById(R.id.latestList);
        latestChips = v.findViewById(R.id.latestChips);

        swipe.setColorSchemeColors(ContextCompat.getColor(requireContext(), R.color.brand));
        swipe.setOnRefreshListener(this::load);
        errorText.setOnClickListener(x -> load());

        v.findViewById(R.id.welcomeCard).setOnClickListener(x -> {
            if (data != null && data.welcomePostNum > 0) PostActivity.open(requireContext(), data.welcomePostNum);
        });
        v.findViewById(R.id.moreNotice).setOnClickListener(x -> main().showBoard("NOTICE"));
        v.findViewById(R.id.moreHot).setOnClickListener(x -> main().showBoard("BEST"));
        v.findViewById(R.id.moreLatest).setOnClickListener(x -> main().showBoard(latestBoard));

        latestChips.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            View chip = group.findViewById(ids.get(0));
            if (chip != null && chip.getTag() != null) {
                latestBoard = chip.getTag().toString();
                renderLatest();
            }
        });

        load();
    }

    private MainActivity main() {
        return (MainActivity) requireActivity();
    }

    private void load() {
        swipe.setRefreshing(true);
        track(ApiClient.api().home()).enqueue(new ApiCallback<HomeData>() {
            @Override
            public void onSuccess(HomeData d) {
                if (!alive()) return;
                swipe.setRefreshing(false);
                errorText.setVisibility(View.GONE);
                data = d;
                render();
            }

            @Override
            public void onError(String message, int httpCode) {
                if (!alive()) return;
                swipe.setRefreshing(false);
                errorText.setText(getString(R.string.home_error, message));
                errorText.setVisibility(View.VISIBLE);
            }
        });
    }

    private void render() {
        if (data.stats != null) {
            statsText.setText(getString(R.string.home_stats,
                    Ui.count(data.stats.todayVisitorCount), Ui.count(data.stats.memberCount)));
            statsText.setVisibility(View.VISIBLE);
        }
        hotSub.setText(getString(R.string.home_hot_sub, data.hotWindowHours));
        fill(noticeList, data.notices, false, R.string.empty_notice);
        fill(hotList, data.hot, true, R.string.empty_hot);
        renderLatest();
    }

    private void renderLatest() {
        if (data == null || data.latest == null) return;
        fill(latestList, data.latest.get(latestBoard), false, R.string.empty_board);
    }

    private void fill(LinearLayout box, List<PostSummary> list, boolean showBoard, int emptyRes) {
        box.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        if (list == null || list.isEmpty()) {
            TextView empty = (TextView) inflater.inflate(R.layout.view_empty_row, box, false);
            empty.setText(emptyRes);
            box.addView(empty);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            PostSummary p = list.get(i);
            if (i > 0) box.addView(PostViews.divider(requireContext()));
            View row = PostViews.inflate(inflater, box);
            PostViews.bind(row, p, showBoard);
            row.setOnClickListener(x -> PostActivity.open(requireContext(), p.num));
            box.addView(row);
        }
    }
}
