package com.jachiclass.app.ui.notify;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.jachiclass.app.R;
import com.jachiclass.app.data.model.NotificationItem;
import com.jachiclass.app.ui.common.Ui;

import java.util.ArrayList;
import java.util.List;

/** 알림 목록. 맨 아래에 "더 불러오는 중" 줄을 붙일 수 있다 */
public class NotificationAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnClick {
        void onClick(NotificationItem item);
    }

    private static final int TYPE_ITEM = 0, TYPE_LOADING = 1;

    private final List<NotificationItem> items = new ArrayList<>();
    private final OnClick onClick;
    private boolean loadingMore;

    public NotificationAdapter(OnClick onClick) {
        this.onClick = onClick;
    }

    public void set(List<NotificationItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public void add(List<NotificationItem> list) {
        if (list == null || list.isEmpty()) return;
        int start = items.size();
        items.addAll(list);
        notifyItemRangeInserted(start, list.size());
    }

    public void setLoadingMore(boolean on) {
        if (loadingMore == on) return;
        loadingMore = on;
        if (on) notifyItemInserted(items.size());
        else notifyItemRemoved(items.size());
    }

    /** 모두 읽음 */
    public void markAllRead() {
        for (NotificationItem n : items) n.read = true;
        notifyDataSetChanged();
    }

    public void changed(NotificationItem item) {
        int i = items.indexOf(item);
        if (i >= 0) notifyItemChanged(i);
    }

    public boolean isEmpty() { return items.isEmpty(); }

    @Override
    public int getItemCount() {
        return items.size() + (loadingMore ? 1 : 0);
    }

    @Override
    public int getItemViewType(int position) {
        return position < items.size() ? TYPE_ITEM : TYPE_LOADING;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_LOADING) {
            return new RecyclerView.ViewHolder(inf.inflate(R.layout.item_loading, parent, false)) {};
        }
        return new Holder(inf.inflate(R.layout.item_notification, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (!(holder instanceof Holder)) return;
        Holder h = (Holder) holder;
        NotificationItem n = items.get(position);
        h.icon.setText(n.icon);
        h.title.setText(n.title);
        h.title.setTextColor(ContextCompat.getColor(h.itemView.getContext(),
                n.read ? R.color.text_secondary : R.color.text_primary));
        h.preview.setVisibility(n.preview == null ? View.GONE : View.VISIBLE);
        h.preview.setText(n.preview);
        h.time.setText(Ui.relative(n.regDate));
        h.dot.setVisibility(n.read ? View.INVISIBLE : View.VISIBLE);
        h.itemView.setBackgroundColor(ContextCompat.getColor(h.itemView.getContext(),
                n.read ? R.color.surface : R.color.brand_softer));
        h.itemView.setOnClickListener(v -> onClick.onClick(n));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView icon, title, preview, time;
        final View dot;

        Holder(View v) {
            super(v);
            icon = v.findViewById(R.id.notiIcon);
            title = v.findViewById(R.id.notiTitle);
            preview = v.findViewById(R.id.notiPreview);
            time = v.findViewById(R.id.notiTime);
            dot = v.findViewById(R.id.notiDot);
        }
    }
}
