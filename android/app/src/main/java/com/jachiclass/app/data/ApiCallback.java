package com.jachiclass.app.data;

import android.util.Log;

import androidx.annotation.NonNull;

import com.jachiclass.app.BuildConfig;

import com.google.gson.Gson;
import com.jachiclass.app.auth.Session;
import com.jachiclass.app.data.model.ApiResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 서버 응답을 성공/실패 두 갈래로 정리한다. (Android에서는 메인 스레드에서 불린다)
 * - 실패 메시지는 서버가 준 한국어 문장을 그대로 쓴다
 * - 로그인 상태에서 401이 오면 (토큰 만료·비밀번호 변경) 앱의 로그인을 지운다
 * - 화면을 닫아서 취소된 요청은 아무것도 부르지 않는다
 */
public abstract class ApiCallback<T> implements Callback<ApiResponse<T>> {
    private static final Gson GSON = new Gson();

    public abstract void onSuccess(T data);

    public abstract void onError(String message, int httpCode);

    @Override
    public void onResponse(@NonNull Call<ApiResponse<T>> call, @NonNull Response<ApiResponse<T>> response) {
        if (call.isCanceled()) return;
        ApiResponse<T> body = response.body();
        if (response.isSuccessful() && body != null && body.ok) {
            onSuccess(body.data);
            return;
        }
        String message = body != null ? body.error : null;
        if (message == null && response.errorBody() != null) {
            try {
                ApiResponse<?> err = GSON.fromJson(response.errorBody().charStream(), ApiResponse.class);
                if (err != null) message = err.error;
            } catch (Exception ignore) {
                // HTML 오류 페이지 등 JSON이 아닌 응답
            }
        }
        if (message == null) message = "요청을 처리하지 못했어요. (" + response.code() + ")";
        Log.w("Jachiclass", "API 오류 " + response.code() + ": " + call.request().url() + " / " + message);
        if (response.code() == 401 && Session.isLoggedIn()) Session.logoutLocal();
        onError(message, response.code());
    }

    @Override
    public void onFailure(@NonNull Call<ApiResponse<T>> call, @NonNull Throwable t) {
        if (call.isCanceled()) return;
        Log.w("Jachiclass", "API 실패: " + call.request().url(), t);
        String message = "서버에 연결하지 못했어요. 인터넷 연결을 확인해 주세요.";
        if (BuildConfig.DEBUG) {
            // 개발 중에만: 실제 원인을 화면에 같이 보여 준다
            message += "\n[" + t.getClass().getSimpleName() + "] " + t.getMessage();
        }
        onError(message, 0);
    }
}
