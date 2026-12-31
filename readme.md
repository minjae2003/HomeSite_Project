# 🏠 자취의 품격

> 자취생들이 생활 꿀팁, 자취 요리 레시피, 질문과 일상을 나누는 자취 커뮤니티

**🔗 서비스 주소: [https://jachiclass.com](https://jachiclass.com)**

JSP/Servlet으로 만든 커뮤니티 웹사이트와 **Android 앱**입니다. 게시판, 댓글, 알림 같은 기본 기능부터 AWS EC2 배포, HTTPS, 검색엔진 등록, 보안 대책까지 실제 서비스 운영에 필요한 과정을 직접 구현하고 운영하고 있습니다.
웹사이트의 DB(MySQL)와 서버(AWS)를 그대로 쓰면서, 앱용 JSON API를 추가해 Android 앱(하이브리드)을 만들었습니다.

<br>

## 📌 목차
- [주요 기능](#-주요-기능)
- [모바일 앱 (Android)](#-모바일-앱-android)
- [기술 스택](#-기술-스택)
- [시스템 구성](#-시스템-구성)
- [보안](#-보안)
- [프로젝트 구조](#-프로젝트-구조)
- [데이터베이스](#-데이터베이스)
- [앱 API](#-앱-api)
- [로컬 실행 방법](#-로컬-실행-방법)
- [배포](#-배포)
- [사용한 오픈소스](#-사용한-오픈소스)

<br>

## ✨ 주요 기능

### 게시판
| 기능 | 설명 |
|---|---|
| 생활 꿀팁/자유 게시판 | 자취꿀팁 · 질문/답변 · 일상/수다 · 요리레시피 카테고리 |
| 공지사항 | 관리자 전용 작성, 고정 공지 / 일반 공지 / **이벤트** 탭, 목록에서 바로 고정·해제 |
| 🔥 실시간 인기글 | 최근 24시간의 **조회 × 1 + 추천 × 5 + 댓글 × 3** 점수로 순위 집계 (롤링 방식) |
| 📌 상단 고정 | 관리자가 자유게시판 글을 목록 맨 위에 고정 |
| 검색 | 제목/본문 검색, 통합검색 (상단 메뉴 검색창) |
| 메인 화면 | 필독 공지, 실시간 인기글, 게시판별 최신글, 처음 온 사람을 위한 **사이트 안내 카드**, 오늘 방문자·회원 수 |
| 추천 · 댓글 | 추천/취소, 댓글 작성·수정·삭제 |

### 글쓰기 에디터
- **Summernote** 기반 WYSIWYG 에디터: 사진을 원하는 위치에 자유롭게 배치
- 사진 크기 조절(100/50/25%), 좌우 정렬, 드래그로 위치 이동
- 붙여넣기(Ctrl+V)·끌어다 놓기로 즉시 업로드
- 동영상, 문서(hwp, pdf, 오피스, 압축파일) 첨부

### 링크 미리보기
- 본문에 주소만 붙여넣으면 **카카오톡처럼 미리보기 카드**(대표 이미지·제목·설명)로 표시
- **유튜브** 링크는 썸네일 + ▶ 재생 버튼 카드로 표시

### 회원
- 회원가입, 로그인, 회원정보 수정, 탈퇴
- **이메일 인증 계정 찾기**: 아이디 찾기·비밀번호 재설정을 가입한 이메일로 안내 (AWS SES), 재설정 링크는 30분 동안 한 번만 사용 가능
- 마이페이지: 내 활동, 프로필(사진·소개·지역·자취 기간·태그), 활동 점수에 따른 등급
- 🔔 알림: 내 글의 댓글·추천, 새 공지, 문의 답변 (종류별 수신 설정)
- 닉네임 변경 시 예전 글·댓글의 작성자 이름도 함께 변경

### 운영 기능
- **📮 1:1 문의**: 회원 → 관리자 문의, 관리자 답변 시 알림 / 게시글 🚨 신고 버튼
- **🚫 금칙어 필터**: 글·댓글·닉네임 검사, 띄어쓰기·숫자·기호를 끼운 우회 표현까지 탐지, 관리자 화면에서 금칙어/예외 단어 관리
- **🖼 사진 자동 검사**: 업로드 사진을 AWS Rekognition으로 검사해 선정적·폭력적·혐오 이미지 차단 (음식·술·수영복 사진 등은 허용)
- **👥 회원 관리** (관리자): 회원 검색·필터, 글·댓글 수 확인, 이용 정지(1·3·7·30일·영구, 사유 안내)·해제, 강제 탈퇴
- **약관·개인정보처리방침·운영정책** 페이지, 회원가입 및 기존 회원 동의 절차(동의 기록 저장, 정책 버전 관리)
- ✅ 자취 시작 체크리스트 (계정별 저장)
- 상단 메뉴 고정: 스크롤해도 메뉴와 검색창이 화면 위에 남음

### 검색엔진 최적화(SEO)
- DB 기반 자동 생성 `sitemap.xml`, `robots.txt`
- 페이지별 `canonical`, `meta description`, Open Graph 태그, 사이트 이름 구조화 데이터(JSON-LD)
- 검색엔진 봇 방문은 조회수·인기글·**방문자 수** 집계에서 제외 (방문자는 실제로 스크롤·클릭하거나 4초 이상 머문 브라우저만, 봇 이름·관리자 계정도 제외)
- Google Search Console, 네이버 서치어드바이저 등록

<br>

## 📱 모바일 앱 (Android)

웹사이트와 같은 계정·같은 데이터를 쓰는 Android 앱입니다. 자주 쓰는 화면은 **네이티브**로, 글쓰기 에디터처럼 웹 기능이 많은 화면은 **WebView**로 여는 하이브리드 방식입니다.

| 화면 | 기능 | 방식 |
|---|---|---|
| 홈 | 방문자·회원 수, 처음 온 사람 안내, 필독 공지, 실시간 인기글, 게시판별 최신글 | 네이티브 |
| 게시판 | [일반 게시판 / 공지사항] 탭, 카테고리 칩, 검색, 당겨서 새로고침, 무한 스크롤 | 네이티브 |
| 글 보기 | 본문·첨부파일, 추천, 댓글 쓰기·삭제, 공유, 글 수정·삭제(글쓴이·관리자) | 네이티브 |
| 알림 | 알림 목록, 안 읽은 수 배지, 모두 읽음, **푸시 알림**(앱을 꺼 둬도 댓글·추천·공지·문의 답변 알림) | 네이티브 |
| 마이 | 프로필, 약관·정책, 로그아웃, **관리자 메뉴**(회원·문의·금칙어 관리, 공지 쓰기) | 네이티브 + WebView |
| 글쓰기·수정, 체크리스트 | 웹과 같은 에디터·체크리스트 (앱 로그인 상태가 웹 화면에도 이어짐) | WebView |

- 로그인 토큰은 휴대폰 안에 **Android Keystore(AES-256-GCM)**로 암호화해 저장
- 앱을 켤 때 서버에 최신 버전을 물어 업데이트 안내
- 웹사이트 상단 메뉴·하단 정보는 앱 안에서 숨기고, 글 등록·수정이 끝나면 앱 화면으로 자동 복귀

<br>

## 🛠 기술 스택

| 구분 | 사용 기술 |
|---|---|
| **Backend** | Java 21, JSP / Servlet (javax), JDBC (JNDI DataSource) |
| **Frontend** | HTML, CSS, JavaScript, jQuery, Summernote |
| **Mobile** | Android (Java, XML, Material 3), Retrofit, OkHttp, Gson, Glide, AndroidX Navigation · WebKit |
| **Push** | Firebase Cloud Messaging (HTTP v1, 서버는 외부 라이브러리 없이 JDK로 OAuth 서명·전송) |
| **Database** | MySQL 8 |
| **WAS / Web Server** | Apache Tomcat 9, Nginx (리버스 프록시) |
| **Infra** | AWS EC2 (Ubuntu 24.04, 서울 리전), 탄력적 IP, IAM 역할 |
| **AI / 외부 서비스** | AWS Rekognition (이미지 유해성 검사), AWS SES (계정 찾기 안내 메일), Firebase Cloud Messaging (앱 푸시) |
| **Domain / HTTPS** | 가비아 도메인, Let's Encrypt (Certbot 자동 갱신) |
| **Library** | jsoup (HTML 정제·파싱), MySQL Connector/J |
| **Tool** | Eclipse, Android Studio, Postman, Git / GitHub |

<br>

## 🏗 시스템 구성

```
                      HTTPS (443)
  사용자 브라우저  ─────────────────▶  Nginx  ───────▶  Tomcat 9  ───────▶  MySQL 8
  (jachiclass.com)        ┌───────▶ (SSL 처리,          (JSP/Servlet
                          │          리버스 프록시)       + /api/* JSON)
  Android 앱  ────────────┘                                │      │
  (JSON API, Bearer 토큰)          └──── AWS EC2 (Ubuntu) ─┼──────┼──┘
        ▲                                                  │      │ 사진 검사 (IAM 역할, SigV4)
        │ 푸시 알림                                         │      ▼
        └──────── Firebase Cloud Messaging ◀───────────────┘  AWS Rekognition (서울 리전)
                  (서비스 계정 OAuth, HTTP v1)
```

- 가비아 DNS의 A 레코드가 EC2 탄력적 IP를 가리킴
- Nginx가 HTTPS를 처리하고 Tomcat(8080)으로 전달
- 인증서는 Let's Encrypt(Certbot)로 발급, 90일마다 자동 갱신
- Rekognition·SES 호출 권한은 **EC2 인스턴스 역할**(필요한 동작만 허용하는 최소 권한)로 받음 → 접근 키를 코드·파일에 두지 않음
- AWS SDK 없이 표준 Java로 인스턴스 메타데이터(IMDSv2)에서 임시 자격증명을 받아 요청에 직접 서명(SigV4)
- 앱은 같은 Nginx·Tomcat의 `/api/*`로 접속하고, 새 알림이 생기면 서버가 10초 안에 FCM으로 푸시를 보냄
- 서버 시간대는 한국 시간(Asia/Seoul), DB는 매일 새벽 자동 백업(7일 보관)

<br>

## 🔒 보안

| 위협 | 대응 |
|---|---|
| **XSS** | 모든 출력에 이스케이프(`HtmlUtil`), 에디터 HTML은 jsoup 화이트리스트로 허용된 태그·속성·스타일만 저장/출력 |
| **CSRF** | 모든 POST 요청에 세션별 토큰 검사(`CsrfFilter`), AJAX는 `X-CSRF-Token` 헤더. 앱 API(`/api/*`)는 쿠키가 아닌 Bearer 토큰만 받으므로 제외 (경로 우회를 막기 위해 `getServletPath()`로 판별) |
| **앱 로그인 토큰 탈취** | 서버에는 토큰 원래 값 대신 SHA-256 해시만 저장, 30일 만료(사용 시 연장), 계정당 기기 5대, 비밀번호 변경·이용 정지 시 무효, 휴대폰에는 Keystore로 암호화 저장 |
| **앱 → 웹 로그인 연결** | 토큰을 주소에 넣지 않고 60초짜리 일회용 코드로 웹 세션 생성, 앱(User-Agent)에서 연 경우만 인정, 이동 주소는 사이트 내부 경로만 허용 |
| **SQL Injection** | 모든 쿼리에 `PreparedStatement` 사용 |
| **비밀번호 유출** | PBKDF2-HMAC-SHA256 해시 + 솔트, 고정 시간 비교 |
| **무작위 대입** | 로그인·아이디/비밀번호 찾기 시도 횟수 제한(아이디별·IP별), 아이디 존재 여부 노출 방지. Nginx 뒤에서도 실제 접속자 IP로 판단(`ClientIp`, 같은 서버의 Nginx가 보낸 `X-Real-IP`만 신뢰) |
| **비밀번호 재설정 링크 탈취** | 링크 토큰은 원래 값 대신 SHA-256 해시만 저장, 30분 만료, 한 번 쓰면 무효, 새로 요청하면 이전 링크 무효 |
| **파일 업로드 공격** | 확장자 화이트리스트, 이미지 매직 넘버 검사, SVG 차단, 저장 파일명 무작위화 |
| **유해 이미지** | AWS Rekognition 자동 검사, 사용자별 검사 횟수 제한(요금 남용 방지) |
| **악성 이용자** | 금칙어 필터, 이용 정지 시 로그인 차단 + 이미 로그인한 세션의 글쓰기 등 요청 차단(`SuspendFilter`) |
| **클라우드 자격증명 유출** | 접근 키 대신 EC2 IAM 역할(최소 권한) 사용 |
| **SSRF** (링크 미리보기) | 글에 실제로 있는 링크만 요청, 사설 IP·AWS 메타데이터 주소 차단, 리다이렉트마다 재검사, 크기·시간 제한 |
| **오픈 리다이렉트** | 이동 주소는 사이트 내부 경로만 허용 |
| **세션 탈취** | 세션 쿠키 `HttpOnly`, URL에 세션 ID 미노출 |
| **정보 노출** | 공통 에러 페이지로 스택 트레이스 숨김 |
| **권한 우회** | 수정·삭제·관리 기능은 서버에서 작성자/관리자 권한 재확인 |

<br>

## 📁 프로젝트 구조

```
BookSite_Project/src/main
├── java
│   ├── api            # 앱용 JSON API, 앱 토큰, 웹 세션 연결, FCM 푸시 발송·앱 로그인 정리
│   ├── board          # 게시글·댓글 DAO/VO, 실시간 인기글 집계
│   ├── checklist      # 자취 체크리스트 저장
│   ├── filter         # 금칙어 필터
│   ├── inquiry        # 1:1 문의
│   ├── mail           # AWS SES 메일 발송 (SigV4 서명)
│   ├── member         # 회원, 로그인 시도 제한, 계정 찾기 메일·비밀번호 재설정, 약관 동의(ConsentFilter), 이용 정지(SuspendFilter)
│   ├── moderation     # AWS Rekognition 사진 검사 (IMDSv2 자격증명, SigV4 서명)
│   ├── mypage         # 마이페이지, 프로필, 등급
│   ├── notification   # 알림
│   ├── preview        # 링크 미리보기 (SSRF 방지)
│   ├── seo            # sitemap.xml, canonical 주소, 검색봇 판별
│   ├── upload         # 글 저장 + 파일 업로드, 에디터 사진 업로드
│   ├── util           # CSRF, XSS 이스케이프, 비밀번호 해시, HTML 정제, JSON 출력, 사이트 정보
│   └── visit          # 방문자 집계
├── webapp
│   ├── main           # 메인, 통합검색, 체크리스트
│   ├── freeboard      # 생활 꿀팁/자유 게시판
│   ├── noticeboard    # 공지사항
│   ├── member         # 회원가입, 로그인, 찾기, 정보수정
│   ├── mypage         # 마이페이지, 알림, 프로필, 계정
│   ├── support        # 1:1 문의
│   ├── policy         # 이용약관, 개인정보처리방침, 운영정책, 동의 화면
│   ├── admin          # 회원 관리, 문의 관리, 금칙어 관리
│   ├── module         # 공통 header / footer
│   ├── css, js        # 스타일, 스크립트
│   └── lib            # jQuery, Summernote
└── SQL                # 테이블 생성 스크립트

android/app/src/main/java/com/jachiclass/app
├── auth               # 로그인 상태(Session), 토큰 암호화 저장(TokenStore)
├── data               # Retrofit API, 응답 모델
├── push               # FCM 푸시 받기·알림 표시
└── ui                 # home, board, post, notify, checklist, my, login, web(WebView)
```

<br>

## 🗄 데이터베이스

| 테이블 | 설명 |
|---|---|
| `MEMBER` / `MEMBER_PROFILE` | 회원(이용 정지 기간·사유 포함) / 프로필 |
| `MEMBER_CONSENT` | 약관·개인정보 동의 기록 (정책 버전별) |
| `PASSWORD_RESET` | 비밀번호 재설정 링크 (토큰 해시, 30분 만료) |
| `BOARD` / `BOARD_COMMENT` / `BOARD_LIKE` / `BOARD_FILE` | 게시글 / 댓글 / 추천 / 첨부파일 |
| `BOARD_VIEW_LOG` | 실시간 인기글 집계용 조회 기록 (7일 보관) |
| `NOTIFICATION` / `NOTIFICATION_SETTING` | 알림 / 알림 수신 설정 |
| `INQUIRY` | 1:1 문의 |
| `BANNED_WORD` | 금칙어 / 예외 단어 |
| `CHECKLIST` / `USER_CHECKLIST` | 자취 체크리스트 |
| `VISIT_LOG` | 방문자 집계 (1년 보관) |
| `APP_TOKEN` | 앱 로그인 (토큰 해시, 기기 이름, 푸시 토큰, 만료 시각) — 1시간마다 만료·탈퇴·비밀번호 변경된 것 자동 삭제 |

### SQL 스크립트 (`src/main/SQL`)
| 파일 | 용도 |
|---|---|
| `01_member.sql` ~ `11_banned_word.sql` | 테이블별 생성 스크립트 (`CREATE TABLE IF NOT EXISTS`) |
| `ALLSQL.sql` | 위 파일 전체를 합친 것 (DB를 처음 만들 때) |
| `13_password_reset.sql` | 비밀번호 재설정 링크용 테이블 |
| `08_sync_nickname.sql`, `12_member_suspend.sql` | 기존 DB를 업데이트할 때 **한 번만** 실행하는 변경 스크립트 (새로 만든 DB에는 실행하지 않음) |
| `14_app_token.sql`, `15_app_token_push.sql` | 앱 로그인·푸시용 테이블 (`ALLSQL.sql`에는 없으므로 따로 실행) |
| `00_reset.sql` | ⚠️ **모든 테이블 삭제** |

> ⚠️ `00_reset.sql`과 `ALLSQL.sql`은 기존 데이터를 모두 지웁니다. 운영 중인 DB에는 새로 추가된 테이블이나 변경 스크립트(예: `11_banned_word.sql`, `12_member_suspend.sql`)만 실행하세요.
>
> 💡 새로 만드는 테이블은 기존 테이블과 같은 문자 정렬 방식(collation)이어야 합니다. 서버마다 MySQL 기본값이 다를 수 있으니 `SHOW TABLE STATUS`로 확인하세요.

<br>

## 🔌 앱 API

`/api/*` 하나의 서블릿(`api.ApiServlet`)이 처리하며, 응답은 항상 `{"ok":true,"data":...}` 또는 `{"ok":false,"error":"..."}` JSON입니다. 로그인이 필요한 요청은 `Authorization: Bearer <토큰>` 헤더를 보냅니다.

| 메서드 | 주소 | 설명 |
|---|---|---|
| POST | `/api/auth/login` · `/api/auth/logout` | 앱 로그인(토큰 발급) / 로그아웃(토큰 삭제) |
| GET | `/api/me` | 내 정보 + 안 읽은 알림 수 |
| POST | `/api/auth/web-session` | WebView 로그인용 60초 일회용 주소 |
| GET | `/api/home` | 홈 화면 (공지, 인기글, 최신글, 통계) |
| GET | `/api/boards?board=&tab=&page=&keyword=` | 게시판 목록·검색 (20개씩) |
| GET · DELETE | `/api/boards/{num}` | 글 보기 (`canEdit` 포함) / 글 삭제 (글쓴이·관리자) |
| GET · POST | `/api/boards/{num}/comments` | 댓글 목록 / 댓글 쓰기 (금칙어 검사) |
| DELETE | `/api/boards/{num}/comments/{commentNum}` | 댓글 삭제 |
| POST | `/api/boards/{num}/like` | 추천 / 취소 |
| GET | `/api/notifications?page=` | 알림 목록 |
| POST | `/api/notifications/{num}/read` · `/api/notifications/read-all` | 읽음 / 모두 읽음 |
| POST | `/api/push/token` | 이 기기를 푸시 받을 기기로 등록 |
| GET | `/api/app/version` | 최신 앱 버전·최소 지원 버전 |

<br>

## 💻 로컬 실행 방법

### 1. 준비
- JDK 21
- Apache Tomcat 9
- MySQL 8
- Eclipse IDE for Enterprise Java (Dynamic Web Project)

### 2. DB 생성
```sql
CREATE DATABASE homesiteproject DEFAULT CHARACTER SET utf8mb4;
USE homesiteproject;
SOURCE BookSite_Project/src/main/SQL/ALLSQL.sql;
```
기본 관리자 계정이 함께 생성됩니다. **처음 로그인한 뒤 반드시 비밀번호를 바꾸세요.**

### 3. DB 연결 설정 (JNDI)
DB 접속 정보는 저장소에 포함하지 않습니다. Tomcat의 `context.xml`에 아래처럼 직접 추가하세요.
```xml
<Resource name="jdbc/homesiteproject"
          auth="Container"
          type="javax.sql.DataSource"
          driverClassName="com.mysql.cj.jdbc.Driver"
          url="jdbc:mysql://localhost:3306/homesiteproject?serverTimezone=Asia/Seoul&amp;characterEncoding=UTF-8"
          username="DB_사용자"
          password="DB_비밀번호"
          maxTotal="20" maxIdle="10" maxWaitMillis="10000"/>
```

### 4. 실행
Eclipse에서 프로젝트를 Tomcat 9 서버에 추가한 뒤 실행하고, `http://localhost:8080/(컨텍스트 경로)/main/index.jsp`로 접속합니다.

> 💡 사진 자동 검사와 메일 발송은 EC2 IAM 역할이 있는 서버에서만 동작합니다. 로컬에서는 사진 검사를 건너뛰고, 메일은 보내는 대신 서버 콘솔에 내용을 출력하므로 별도 설정이 필요 없습니다.

### 5. Android 앱 (선택)
1. Android Studio에서 `android` 폴더를 엽니다.
2. [Firebase 콘솔](https://console.firebase.google.com)에서 패키지 `com.jachiclass.app`으로 앱을 등록하고 `google-services.json`을 `android/app/`에 넣습니다.
3. 서버 푸시용 서비스 계정 키를 `~/.jachiclass/firebase-service-account.json`에 둡니다. 없으면 푸시만 꺼지고 나머지는 그대로 동작합니다.
4. DB에 `14_app_token.sql`, `15_app_token_push.sql`을 실행합니다.
5. Tomcat을 켜고 에뮬레이터(Google Play 포함)에서 실행합니다. debug 빌드는 `http://10.0.2.2:8080/HomeSite_Project/`(에뮬레이터에서 본 PC)로, release 빌드는 `https://jachiclass.com/`으로 접속합니다.

> `google-services.json`, 서비스 계정 키, 앱 서명 키(`.jks`)는 저장소에 올리지 않습니다 (`android/.gitignore`).

<br>

## 🚀 배포

1. Eclipse에서 WAR 파일로 내보내기
2. EC2 서버로 WAR 업로드 후 배포 스크립트 실행 (기존 버전 백업 → 새 버전 배포 → 응답 확인)
3. 새 테이블이 추가된 경우, 해당 테이블의 SQL만 서버 DB에 실행
4. (최초 1회) EC2 인스턴스에 `rekognition:DetectModerationLabels`, `ses:SendEmail`만 허용하는 IAM 역할 연결 — 사진 자동 검사·계정 찾기 메일용 (SES에서 보내는 도메인 인증 필요)
5. (최초 1회) Firebase 서비스 계정 키를 `/opt/tomcat/conf/firebase-service-account.json`에 두기 (소유자 tomcat, 권한 600) — 앱 푸시용
6. 앱은 Android Studio의 **Generate Signed APK**(release)로 만들어 배포 (현재 지인 테스트 중, Play 스토어 출시는 1차 완성 후 결정)

> 접속 키, DB 비밀번호 등 비밀 정보는 저장소에 올리지 않습니다.

<br>

## 📦 사용한 오픈소스

| 라이브러리 | 용도 | 라이선스 |
|---|---|---|
| [jsoup](https://jsoup.org/) | HTML 정제(XSS 방지), 링크 미리보기 파싱 | MIT |
| [Summernote](https://summernote.org/) | 글쓰기 에디터 | MIT |
| [jQuery](https://jquery.com/) | Summernote 의존성 | MIT |
| [Fluent Emoji](https://github.com/microsoft/fluentui-emoji) | 사이트 아이콘(🏠) | MIT |
| [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) | MySQL JDBC 드라이버 | GPLv2 (FOSS 예외) |
| [Retrofit](https://square.github.io/retrofit/) · [OkHttp](https://square.github.io/okhttp/) | 앱 ↔ 서버 통신 | Apache 2.0 |
| [Gson](https://github.com/google/gson) | 앱 JSON 변환 | Apache 2.0 |
| [Glide](https://github.com/bumptech/glide) | 앱 이미지 불러오기 | BSD, MIT, Apache 2.0 |
| [AndroidX](https://developer.android.com/jetpack/androidx) · [Material Components](https://github.com/material-components/material-components-android) | 앱 화면 구성 | Apache 2.0 |
| [Firebase Cloud Messaging](https://firebase.google.com/docs/cloud-messaging) | 앱 푸시 알림 | Apache 2.0 (SDK) |

<br>

---

<p align="center">© 2026 자취의 품격</p>
