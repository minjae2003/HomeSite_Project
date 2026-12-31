package com.jachiclass.app.ui.common;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.jachiclass.app.R;

/** 게시판 코드 → 이름·색 (웹사이트의 게시판 구분과 같음) */
public final class Boards {
    private Boards() {}

    /** 홈 화면의 "더보기"가 게시판 탭에 넘기는 값 (게시판 탭이 열리면 한 번 쓰고 지움) */
    public static String pending;
    /** 글쓰기·수정을 마치고 돌아오면 true. 게시판 화면이 보일 때 목록을 새로 불러온다 */
    public static boolean refresh;
    /** 글 수정을 마친 글 번호. 그 글 화면이 다시 보일 때 내용을 새로 불러온다 */
    public static int edited;

    public static String label(String code) {
        if (code == null) return "게시판";
        switch (code) {
            case "TIP": return "꿀팁";
            case "FREE": return "자유";
            case "QNA": return "질문";
            case "RECIPE": return "레시피";
            case "NOTICE": return "공지";
            case "EVENT": return "이벤트";
            case "BEST": return "인기";
            default: return "전체";
        }
    }

    public static int color(Context ctx, String code) {
        int res;
        if (code == null) code = "";
        switch (code) {
            case "TIP": res = R.color.board_tip; break;
            case "FREE": res = R.color.board_free; break;
            case "QNA": res = R.color.board_qna; break;
            case "RECIPE": res = R.color.board_recipe; break;
            case "NOTICE": res = R.color.board_notice; break;
            case "EVENT": res = R.color.board_event; break;
            default: res = R.color.text_secondary;
        }
        return ContextCompat.getColor(ctx, res);
    }
}
