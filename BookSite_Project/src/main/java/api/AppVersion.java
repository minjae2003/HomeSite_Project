package api;

/**
 * 앱 버전 정보 (GET /api/app/version).
 * 새 APK를 배포할 때 여기 숫자를 올리고 서버에 다시 배포한다.
 * - LATEST_CODE: 최신 앱의 versionCode (app/build.gradle.kts의 versionCode와 같게)
 * - MIN_CODE: 이 값보다 낮은 앱은 "업데이트해야 쓸 수 있어요" (서버 API가 크게 바뀔 때만 올림)
 */
final class AppVersion {
    static final int LATEST_CODE = 1;
    static final String LATEST_NAME = "1.0";
    static final int MIN_CODE = 1;
    /** 새 버전을 내려받을 전체 주소. 아직 배포 방법을 정하지 않아 null (6~7주차에 APK 주소 또는 Play 스토어 주소) */
    static final String DOWNLOAD_URL = null;
    static final String NOTES = "첫 번째 테스트 버전";

    private AppVersion() {}
}
