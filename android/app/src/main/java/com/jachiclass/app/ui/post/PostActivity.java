package com.jachiclass.app.ui.post;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.Comment;
import com.jachiclass.app.data.model.LikeResult;
import com.jachiclass.app.data.model.PostDetail;
import com.jachiclass.app.ui.common.Boards;
import com.jachiclass.app.ui.web.WebActivity;
import com.jachiclass.app.ui.common.Ui;
import com.jachiclass.app.ui.login.LoginActivity;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** 글 보기: 본문(웹과 같은 HTML), 첨부파일, 좋아요, 댓글 보기·쓰기·삭제 */
public class PostActivity extends AppCompatActivity {

    private static final String EXTRA_NUM = "num";

    public static void open(Context ctx, int num) {
        Intent i = new Intent(ctx, PostActivity.class);
        i.putExtra(EXTRA_NUM, num);
        ctx.startActivity(i);
    }

    private int num;
    private PostDetail post;
    private MaterialToolbar toolbar;
    private boolean wasLoggedIn;
    private final List<Call<?>> calls = new ArrayList<>();

    private NestedScrollView scroll;
    private ProgressBar loading;
    private TextView boardLabel, subject, writer, meta, commentHeader, commentEmpty;
    private ImageView avatar;
    private WebView content;
    private LinearLayout attachmentList, commentList, commentBar;
    private MaterialButton likeButton, loginToComment;
    private EditText commentInput;
    private ImageButton sendButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_post);
        num = getIntent().getIntExtra(EXTRA_NUM, 0);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setOnMenuItemClickListener(item -> {
            if (post == null) return false;
            if (item.getItemId() == R.id.action_share) {
                share();
                return true;
            }
            if (item.getItemId() == R.id.action_edit) {
                edit();
                return true;
            }
            if (item.getItemId() == R.id.action_delete) {
                confirmDelete();
                return true;
            }
            if (item.getItemId() == R.id.action_browser) {
                openExternal(ApiClient.absolute(post.webPath));
                return true;
            }
            return false;
        });

        scroll = findViewById(R.id.scroll);
        loading = findViewById(R.id.loading);
        boardLabel = findViewById(R.id.boardLabel);
        subject = findViewById(R.id.subject);
        writer = findViewById(R.id.writer);
        meta = findViewById(R.id.meta);
        avatar = findViewById(R.id.avatar);
        content = findViewById(R.id.content);
        attachmentList = findViewById(R.id.attachmentList);
        likeButton = findViewById(R.id.likeButton);
        commentHeader = findViewById(R.id.commentHeader);
        commentEmpty = findViewById(R.id.commentEmpty);
        commentList = findViewById(R.id.commentList);
        commentBar = findViewById(R.id.commentBar);
        commentInput = findViewById(R.id.commentInput);
        sendButton = findViewById(R.id.sendButton);
        loginToComment = findViewById(R.id.loginToComment);

        setupContentView();
        likeButton.setOnClickListener(v -> toggleLike());
        sendButton.setOnClickListener(v -> sendComment());
        loginToComment.setOnClickListener(v -> LoginActivity.open(this));

        wasLoggedIn = Session.isLoggedIn();
        updateCommentBar();
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 로그인 화면에 다녀왔으면 내 좋아요·내 댓글 표시를 다시 받는다
        if (wasLoggedIn != Session.isLoggedIn()) {
            wasLoggedIn = Session.isLoggedIn();
            updateCommentBar();
            load();
        } else if (Boards.edited == num) {
            // 글 수정 화면에서 저장하고 돌아온 경우
            Boards.edited = 0;
            load();
        }
    }

    @Override
    protected void onDestroy() {
        for (Call<?> c : calls) c.cancel();
        content.destroy();
        super.onDestroy();
    }

    private <T extends Call<?>> T track(T call) {
        calls.add(call);
        return call;
    }

    /** 본문 WebView: 자바스크립트 끔, 링크는 외부 브라우저로 */
    private void setupContentView() {
        WebSettings s = content.getSettings();
        s.setJavaScriptEnabled(false);
        s.setAllowFileAccess(false);
        s.setDomStorageEnabled(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        content.setVerticalScrollBarEnabled(false);
        content.setBackgroundColor(ContextCompat.getColor(this, R.color.surface));
        content.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                openLink(request.getUrl());
                return true;
            }
        });
    }

    // ---------- 불러오기 ----------

    private void load() {
        loading.setVisibility(post == null ? View.VISIBLE : View.GONE);
        track(ApiClient.api().post(num)).enqueue(new ApiCallback<PostDetail>() {
            @Override
            public void onSuccess(PostDetail d) {
                if (isFinishing()) return;
                loading.setVisibility(View.GONE);
                post = d;
                bind();
                loadComments();
            }

            @Override
            public void onError(String message, int httpCode) {
                if (isFinishing()) return;
                loading.setVisibility(View.GONE);
                Toast.makeText(PostActivity.this, message, Toast.LENGTH_SHORT).show();
                if (post == null) finish();
            }
        });
    }

    private void bind() {
        scroll.setVisibility(View.VISIBLE);
        // 수정·삭제 메뉴: 글쓴이 본인 또는 관리자
        toolbar.getMenu().findItem(R.id.action_edit).setVisible(post.canEdit && post.editPath != null);
        toolbar.getMenu().findItem(R.id.action_delete).setVisible(post.canEdit);
        String code = post.isEvent() ? "EVENT" : post.board;
        boardLabel.setText(Boards.label(code));
        ViewCompat.setBackgroundTintList(boardLabel, ColorStateList.valueOf(Boards.color(this, code)));
        subject.setText(post.subject);
        writer.setText(post.writerNickname);
        meta.setText(getString(R.string.detail_meta, Ui.full(post.regDate), Ui.count(post.readcount)));
        Ui.avatar(avatar, post.writerProfileUrl);

        content.loadDataWithBaseURL(ApiClient.origin() + "/", wrapHtml(post.contentHtml), "text/html", "utf-8", null);

        attachmentList.removeAllViews();
        if (post.attachments != null) {
            LayoutInflater inf = getLayoutInflater();
            for (PostDetail.Attachment a : post.attachments) {
                TextView row = (TextView) inf.inflate(R.layout.item_attachment, attachmentList, false);
                row.setText(getString(R.string.attachment_row, a.name, Formatter.formatShortFileSize(this, a.size)));
                row.setOnClickListener(v -> openExternal(ApiClient.absolute(a.url)));
                attachmentList.addView(row);
            }
        }
        showLike(post.liked, post.likeCount);
    }

    /** 웹 글 보기 화면과 비슷한 글꼴·간격, 사진·동영상은 화면 폭에 맞춤 */
    private static String wrapHtml(String body) {
        return "<!DOCTYPE html><html><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<style>"
                + "body{margin:0;padding:0;font-size:16px;line-height:1.75;color:#1F2937;word-break:break-word;"
                + "font-family:-apple-system,'Noto Sans KR',sans-serif;background:#fff}"
                + "img,video,iframe{max-width:100%;height:auto;border-radius:10px;display:block;margin:12px 0}"
                + "a{color:#EA580C}p{margin:0 0 12px}pre,code{white-space:pre-wrap;background:#F3F4F6;border-radius:6px}"
                + "blockquote{margin:12px 0;padding:8px 14px;border-left:4px solid #FDBA74;background:#FFF7ED;color:#7C2D12}"
                + "table{border-collapse:collapse;max-width:100%}td,th{border:1px solid #E5E7EB;padding:6px}"
                + "</style></head><body>" + (body == null ? "" : body) + "</body></html>";
    }

    // ---------- 좋아요 ----------

    private void showLike(boolean liked, int count) {
        likeButton.setText(getString(R.string.like_count, Ui.count(count)));
        likeButton.setIconResource(liked ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        int color = ContextCompat.getColor(this, liked ? R.color.brand : R.color.text_secondary);
        likeButton.setIconTint(ColorStateList.valueOf(color));
        likeButton.setTextColor(color);
        likeButton.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, liked ? R.color.brand : R.color.divider)));
    }

    private void toggleLike() {
        if (post == null) return;
        if (!Session.isLoggedIn()) {
            LoginActivity.open(this);
            return;
        }
        likeButton.setEnabled(false);
        track(ApiClient.api().like(num)).enqueue(new ApiCallback<LikeResult>() {
            @Override
            public void onSuccess(LikeResult r) {
                likeButton.setEnabled(true);
                post.liked = r.liked;
                post.likeCount = r.likeCount;
                showLike(r.liked, r.likeCount);
            }

            @Override
            public void onError(String message, int httpCode) {
                likeButton.setEnabled(true);
                Toast.makeText(PostActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ---------- 댓글 ----------

    private void loadComments() {
        track(ApiClient.api().comments(num)).enqueue(new ApiCallback<Comment.Page>() {
            @Override
            public void onSuccess(Comment.Page page) {
                renderComments(page.items);
            }

            @Override
            public void onError(String message, int httpCode) {
                commentEmpty.setText(message);
                commentEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderComments(List<Comment> items) {
        commentList.removeAllViews();
        int n = items == null ? 0 : items.size();
        commentHeader.setText(getString(R.string.comment_header, n));
        commentEmpty.setText(R.string.comment_empty);
        commentEmpty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        if (n == 0) return;
        LayoutInflater inf = getLayoutInflater();
        boolean admin = Session.isAdmin();
        for (int i = 0; i < n; i++) {
            Comment c = items.get(i);
            if (i > 0) {
                View d = new View(this);
                d.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));
                d.setBackgroundColor(ContextCompat.getColor(this, R.color.divider));
                commentList.addView(d);
            }
            View row = inf.inflate(R.layout.item_comment, commentList, false);
            ((TextView) row.findViewById(R.id.commentWriter)).setText(c.writerNickname);
            ((TextView) row.findViewById(R.id.commentTime)).setText(Ui.relative(c.regDate));
            ((TextView) row.findViewById(R.id.commentContent)).setText(c.content);
            TextView del = row.findViewById(R.id.commentDelete);
            if (c.mine || admin) {
                del.setVisibility(View.VISIBLE);
                del.setOnClickListener(v -> confirmDelete(c));
            } else {
                del.setVisibility(View.GONE);
            }
            if (c.mine) ((TextView) row.findViewById(R.id.commentWriter)).setTextColor(ContextCompat.getColor(this, R.color.brand_dark));
            commentList.addView(row);
        }
    }

    private void updateCommentBar() {
        boolean in = Session.isLoggedIn();
        commentBar.setVisibility(in ? View.VISIBLE : View.GONE);
        loginToComment.setVisibility(in ? View.GONE : View.VISIBLE);
    }

    private void sendComment() {
        String text = commentInput.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, R.string.comment_need_text, Toast.LENGTH_SHORT).show();
            return;
        }
        sendButton.setEnabled(false);
        track(ApiClient.api().writeComment(num, text)).enqueue(new ApiCallback<Comment.Page>() {
            @Override
            public void onSuccess(Comment.Page page) {
                sendButton.setEnabled(true);
                commentInput.setText("");
                Ui.hideKeyboard(commentInput);
                renderComments(page.items);
                scroll.post(() -> scroll.smoothScrollTo(0, commentList.getBottom()));
            }

            @Override
            public void onError(String message, int httpCode) {
                sendButton.setEnabled(true);
                Toast.makeText(PostActivity.this, message, Toast.LENGTH_LONG).show();   // 금칙어 안내 등
            }
        });
    }

    private void confirmDelete(Comment c) {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.comment_delete_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) ->
                        track(ApiClient.api().deleteComment(num, c.commentNum)).enqueue(new ApiCallback<Comment.Page>() {
                            @Override
                            public void onSuccess(Comment.Page page) {
                                renderComments(page.items);
                            }

                            @Override
                            public void onError(String message, int httpCode) {
                                Toast.makeText(PostActivity.this, message, Toast.LENGTH_SHORT).show();
                            }
                        }))
                .show();
    }

    // ---------- 링크·공유 ----------

    private void share() {
        String url = ApiClient.absolute(post.webPath);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, post.subject);
        send.putExtra(Intent.EXTRA_TEXT, post.subject + "\n" + url);
        startActivity(Intent.createChooser(send, getString(R.string.share_title)));
    }

    /** 본문 링크: 우리 사이트의 다른 글이면 앱에서, 아니면 브라우저로 */
    private void openLink(@NonNull Uri uri) {
        if (ApiClient.isOurHost(uri) && uri.getPath() != null && uri.getPath().endsWith("/content.jsp")) {
            String n = uri.getQueryParameter("num");
            if (n != null && n.matches("\\d{1,9}")) {
                open(this, Integer.parseInt(n));
                return;
            }
        }
        openExternal(uri.toString());
    }

    private void openExternal(String url) {
        if (url == null) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- 글 수정·삭제 (글쓴이 본인 또는 관리자) ----------

    /** 수정은 웹 에디터를 앱 안에서 연다 (첨부파일 바꾸기·이미지 검사 그대로) */
    private void edit() {
        if (post == null || post.editPath == null) return;
        WebActivity.openEdit(this, getString(R.string.post_edit_title), ApiClient.page(post.editPath), num);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.post_delete_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.post_delete, (d, w) -> deletePost())
                .show();
    }

    private void deletePost() {
        track(ApiClient.api().deletePost(num)).enqueue(new ApiCallback<Object>() {
            @Override
            public void onSuccess(Object data) {
                if (isFinishing()) return;
                Toast.makeText(PostActivity.this, R.string.post_deleted, Toast.LENGTH_SHORT).show();
                Boards.refresh = true;   // 게시판 목록에서 지워진 글이 빠지도록
                finish();
            }

            @Override
            public void onError(String message, int httpCode) {
                if (!isFinishing()) Toast.makeText(PostActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
