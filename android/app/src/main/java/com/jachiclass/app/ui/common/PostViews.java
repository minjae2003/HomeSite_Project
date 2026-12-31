package com.jachiclass.app.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.jachiclass.app.R;
import com.jachiclass.app.data.model.PostSummary;

/** 글 목록 한 줄(item_post.xml)을 만들고 채운다. 홈·게시판이 같이 쓴다 */
public final class PostViews {
    private PostViews() {}

    public static View inflate(LayoutInflater inflater, ViewGroup parent) {
        return inflater.inflate(R.layout.item_post, parent, false);
    }

    /** showBoard: 게시판 이름표를 보일지 (한 게시판만 보는 목록에서는 숨김) */
    public static void bind(View v, PostSummary p, boolean showBoard) {
        Context ctx = v.getContext();
        TextView badge = v.findViewById(R.id.postBadge);
        TextView flags = v.findViewById(R.id.postFlags);
        TextView title = v.findViewById(R.id.postTitle);
        TextView meta = v.findViewById(R.id.postMeta);
        TextView likes = v.findViewById(R.id.postLikes);
        TextView comments = v.findViewById(R.id.postComments);
        ImageView avatar = v.findViewById(R.id.postAvatar);

        String boardCode = p.isEvent() ? "EVENT" : p.board;
        if (showBoard) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(Boards.label(boardCode));
            ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(Boards.color(ctx, boardCode)));
        } else {
            badge.setVisibility(View.GONE);
        }

        if (p.isPinned()) {
            flags.setVisibility(View.VISIBLE);
            flags.setText(R.string.flag_pinned);
        } else if (!showBoard && p.isEvent()) {
            flags.setVisibility(View.VISIBLE);
            flags.setText(R.string.flag_event);
        } else {
            flags.setVisibility(View.GONE);
        }

        title.setText(p.subject);
        String nick = p.writerNickname == null ? "" : p.writerNickname;
        meta.setText(ctx.getString(R.string.post_meta, nick, Ui.relative(p.regDate), Ui.count(p.readcount)));
        likes.setText(Ui.count(p.likeCount));
        comments.setText(Ui.count(p.commentCount));
        likes.setTextColor(ContextCompat.getColor(ctx, p.likeCount > 0 ? R.color.brand : R.color.text_tertiary));
        Ui.avatar(avatar, p.writerProfileUrl);
    }

    /** 카드 안 목록의 줄 사이 구분선 */
    public static View divider(Context ctx) {
        View d = new View(ctx);
        ViewGroup.MarginLayoutParams lp = new ViewGroup.MarginLayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 1));
        lp.setMarginStart(Ui.dp(ctx, 16));
        lp.setMarginEnd(Ui.dp(ctx, 16));
        d.setLayoutParams(lp);
        d.setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider));
        return d;
    }
}
