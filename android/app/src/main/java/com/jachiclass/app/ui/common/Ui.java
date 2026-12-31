package com.jachiclass.app.ui.common;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.jachiclass.app.R;
import com.jachiclass.app.data.ApiClient;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** 화면 공통 도구: 시간 표시, dp, 키보드, 프로필 사진 */
public final class Ui {
    private Ui() {}

    private static final TimeZone KST = TimeZone.getTimeZone("Asia/Seoul");

    private static Date parse(String s) {
        if (s == null) return null;
        SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.KOREA);
        in.setTimeZone(KST);
        try {
            return in.parse(s);
        } catch (ParseException e) {
            return null;
        }
    }

    private static String format(Date d, String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.KOREA);
        f.setTimeZone(KST);
        return f.format(d);
    }

    /** 목록용: 방금 전, 5분 전, 오늘 14:20, 12.03, 25.12.03 */
    public static String relative(String s) {
        Date d = parse(s);
        if (d == null) return "";
        long diff = System.currentTimeMillis() - d.getTime();
        if (diff < 60_000L) return "방금 전";
        if (diff < 3_600_000L) return (diff / 60_000L) + "분 전";
        Calendar now = Calendar.getInstance(KST, Locale.KOREA);
        Calendar c = Calendar.getInstance(KST, Locale.KOREA);
        c.setTime(d);
        boolean sameYear = now.get(Calendar.YEAR) == c.get(Calendar.YEAR);
        if (sameYear && now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)) return format(d, "HH:mm");
        return sameYear ? format(d, "MM.dd") : format(d, "yy.MM.dd");
    }

    /** 상세용: 2026.12.29 14:20 */
    public static String full(String s) {
        Date d = parse(s);
        return d == null ? "" : format(d, "yyyy.MM.dd HH:mm");
    }

    public static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    public static void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    /** 프로필 사진 (없으면 회색 원) */
    public static void avatar(ImageView view, String path) {
        String url = ApiClient.absolute(path);
        if (url == null) {
            Glide.with(view).clear(view);
            view.setImageResource(R.drawable.avatar_placeholder);
            return;
        }
        Glide.with(view)
                .load(url)
                .circleCrop()
                .placeholder(R.drawable.avatar_placeholder)
                .error(R.drawable.avatar_placeholder)
                .into(view);
    }

    public static String count(int n) {
        if (n >= 10000) return String.format(Locale.KOREA, "%.1f만", n / 10000f);
        if (n >= 1000) return String.format(Locale.KOREA, "%.1f천", n / 1000f);
        return String.valueOf(n);
    }
}
