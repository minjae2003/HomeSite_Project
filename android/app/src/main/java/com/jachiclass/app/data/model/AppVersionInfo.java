package com.jachiclass.app.data.model;

/** GET /api/app/version */
public class AppVersionInfo {
    public int latestVersionCode;
    public String latestVersionName;
    public int minVersionCode;      // 이보다 낮은 앱은 업데이트해야 쓸 수 있음
    public String downloadUrl;      // 없으면 null
    public String notes;
}
