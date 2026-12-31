package com.jachiclass.app.ui.login;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.jachiclass.app.R;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.ApiCallback;
import com.jachiclass.app.data.ApiClient;
import com.jachiclass.app.data.model.ApiResponse;
import com.jachiclass.app.data.model.LoginResult;
import com.jachiclass.app.ui.common.Ui;
import com.jachiclass.app.ui.web.WebActivity;

import retrofit2.Call;

/** 로그인: 웹사이트와 같은 아이디·비밀번호. 회원가입·찾기는 기존 웹 화면 */
public class LoginActivity extends AppCompatActivity {

    public static void open(Context ctx) {
        ctx.startActivity(new Intent(ctx, LoginActivity.class));
    }

    private TextInputLayout idLayout, pwLayout;
    private EditText idInput, pwInput;
    private TextView errorText;
    private MaterialButton loginButton;
    private ProgressBar progress;
    private Call<?> call;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        idLayout = findViewById(R.id.idLayout);
        pwLayout = findViewById(R.id.pwLayout);
        idInput = findViewById(R.id.idInput);
        pwInput = findViewById(R.id.pwInput);
        errorText = findViewById(R.id.errorText);
        loginButton = findViewById(R.id.loginButton);
        progress = findViewById(R.id.progress);

        loginButton.setOnClickListener(v -> login());
        pwInput.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
        findViewById(R.id.signupLink).setOnClickListener(v ->
                WebActivity.open(this, getString(R.string.signup), "member/memberForm.jsp"));
        findViewById(R.id.findLink).setOnClickListener(v ->
                WebActivity.open(this, getString(R.string.find_account), "member/findId.jsp"));
    }

    @Override
    protected void onDestroy() {
        if (call != null) call.cancel();
        super.onDestroy();
    }

    private void login() {
        String id = idInput.getText().toString().trim();
        String pw = pwInput.getText().toString();
        idLayout.setError(null);
        pwLayout.setError(null);
        errorText.setVisibility(View.GONE);
        if (id.isEmpty()) {
            idLayout.setError(getString(R.string.need_id));
            return;
        }
        if (pw.isEmpty()) {
            pwLayout.setError(getString(R.string.need_pw));
            return;
        }
        Ui.hideKeyboard(pwInput);
        setBusy(true);

        String device = (Build.MANUFACTURER + " " + Build.MODEL).trim();
        Call<ApiResponse<LoginResult>> c = ApiClient.api().login(id, pw, device);
        call = c;
        c.enqueue(new ApiCallback<LoginResult>() {
            @Override
            public void onSuccess(LoginResult r) {
                setBusy(false);
                Session.login(r);
                com.jachiclass.app.push.Push.sync();   // 이 기기로 푸시 받기
                if (r.member != null && r.member.needsConsent) {
                    new MaterialAlertDialogBuilder(LoginActivity.this)
                            .setTitle(R.string.consent_title)
                            .setMessage(R.string.consent_message)
                            .setPositiveButton(R.string.ok, (d, w) -> finish())
                            .setCancelable(false)
                            .show();
                    return;
                }
                String nick = r.member != null ? r.member.nickname : id;
                Toast.makeText(LoginActivity.this, getString(R.string.welcome, nick), Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message, int httpCode) {
                setBusy(false);
                errorText.setText(message);
                errorText.setVisibility(View.VISIBLE);
            }
        });
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "" : getString(R.string.login));
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        idInput.setEnabled(!busy);
        pwInput.setEnabled(!busy);
    }
}
