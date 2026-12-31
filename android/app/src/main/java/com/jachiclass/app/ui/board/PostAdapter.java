package com.jachiclass.app.ui.board;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.jachiclass.app.R;
import com.jachiclass.app.data.model.PostSummary;
import com.jachiclass.app.ui.common.PostViews;

import java.util.ArrayList;
import java.util.List;

/** 게시판 글 목록. 끝까지 내리면 맨 아래에 "불러오는 중" 줄이 붙는다 */
public class PostAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnPostClick {
        void onClick(PostSummary post);
    }

    private static final int TYPE_POST = 0, TYPE_LOADING = 1;

    private final List<PostSummary> items = new ArrayList<>();
    private final OnPostClick onClick;
    private boolean loading;
    private boolean showBoard = true;

    public PostAdapter(OnPostClick onClick) {
        this.onClick = onClick;
    }

    public void setShowBoard(boolean show) {
        showBoard = show;
    }

    public void clear() {
        items.clear();
        loading = false;
        notifyDataSetChanged();
    }

    public void addAll(List<PostSummary> more) {
        if (more == null || more.isEmpty()) return;
        int start = items.size();
        items.addAll(more);
        notifyItemRangeInserted(start, more.size());
    }

    public void setLoading(boolean on) {
        if (loading == on) return;
        loading = on;
        if (on) notifyItemInserted(items.size());
        else notifyItemRemoved(items.size());
    }

    public int postCount() {
        return items.size();
    }

    @Override
    public int getItemCount() {
        return items.size() + (loading ? 1 : 0);
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_POST : TYPE_LOADING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        View v = viewType == TYPE_POST ? PostViews.inflate(inf, parent) : inf.inflate(R.layout.item_loading, parent, false);
        return new RecyclerView.ViewHolder(v) { };
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (getItemViewType(position) != TYPE_POST) return;
        PostSummary p = items.get(position);
        PostViews.bind(holder.itemView, p, showBoard);
        holder.itemView.setOnClickListener(v -> onClick.onClick(p));
    }
}
