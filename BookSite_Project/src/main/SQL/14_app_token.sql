-- 모바일 앱 로그인 토큰 (토큰 원본은 저장하지 않고 SHA-256 값만 저장)
-- 시각은 서버 시간대와 상관없게 Java 밀리초(epoch)로 저장
-- MEMBER와 FK를 걸지 않는다 (서버 DB 콜레이션 차이로 FK 생성이 실패하는 것을 피함, 탈퇴 회원 토큰은 사용 시 자동 폐기)
-- 서버 DB에는 이 파일만 실행하면 됩니다 (기존 데이터는 건드리지 않음)
CREATE TABLE IF NOT EXISTS APP_TOKEN (
    token_hash  CHAR(64)     NOT NULL PRIMARY KEY,
    member_id   VARCHAR(50)  NOT NULL,
    device_name VARCHAR(100) NULL,
    created_at  BIGINT       NOT NULL,
    last_used   BIGINT       NOT NULL,
    expires_at  BIGINT       NOT NULL,
    KEY idx_app_token_member (member_id),
    KEY idx_app_token_expires (expires_at)
);
