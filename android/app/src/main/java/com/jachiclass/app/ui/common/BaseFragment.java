package com.jachiclass.app.ui.common;

import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** 화면이 사라질 때 진행 중인 서버 요청을 취소한다 (닫힌 화면을 고치다가 앱이 죽는 것 방지) */
public abstract class BaseFragment extends Fragment {
    private final List<Call<?>> calls = new ArrayList<>();

    protected <T extends Call<?>> T track(T call) {
        calls.add(call);
        return call;
    }

    /** 응답이 왔을 때 화면이 아직 살아 있는지 */
    protected boolean alive() {
        return isAdded() && getView() != null;
    }

    @Override
    public void onDestroyView() {
        for (Call<?> c : calls) c.cancel();
        calls.clear();
        super.onDestroyView();
    }
}
