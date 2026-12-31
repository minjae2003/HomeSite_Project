-- 앱 푸시 알림: 앱 로그인(APP_TOKEN)마다 푸시 받을 기기 주소(FCM 토큰)를 붙인다
-- 기존 데이터는 그대로 (칸 하나 추가). 로그아웃하면 그 줄이 지워지므로 푸시도 멈춘다.
ALTER TABLE APP_TOKEN ADD COLUMN push_token VARCHAR(255) NULL;
CREATE INDEX idx_app_token_push ON APP_TOKEN (push_token);
