# 이메일 링크 인증 리다이렉트 시퀀스

## 개요

메일 본문에 포함된 URL 클릭 시 회원 전용 페이지로 안전하게 이동하기 위한 인증 처리 흐름.

- 이메일 링크: `{app.email-url}?targetUrl={프론트 경로}`
- 백엔드 엔드포인트: `GET /api/be/v2/users/email-redirect?targetUrl=...`
- 쿠키 기반 JWT 인증 (HttpOnly)

---

## 시퀀스 다이어그램

### Case 1 — 로그인 상태 (유효한 accessToken 쿠키 보유)

```
사용자                  브라우저                  백엔드
  |                       |                        |
  |-- 이메일 링크 클릭 -->|                        |
  |                       |-- GET /v2/users/email-redirect?targetUrl=/measure/123
  |                       |   (쿠키 자동 포함)     |
  |                       |                        |-- accessToken 쿠키 검증
  |                       |                        |-- 유효 확인
  |                       |<-- 302 /measure/123 ---|
  |<-- 페이지 렌더링 -----|                        |
```

### Case 2 — 비로그인 상태 (쿠키 없음 또는 만료)

```
사용자                  브라우저                  백엔드                    SSO
  |                       |                        |                         |
  |-- 이메일 링크 클릭 -->|                        |                         |
  |                       |-- GET /v2/users/email-redirect?targetUrl=/measure/123
  |                       |                        |                         |
  |                       |                        |-- 쿠키 없음/만료 확인   |
  |                       |<-- 302 SSO주소?relay=/measure/123               |
  |                       |                        |                         |
  |                       |-- SSO 로그인 페이지 접근 --------------------> |
  |<-- SSO 로그인 화면 ---|                        |                         |
  |                       |                        |                         |
  |-- 로그인 완료 ------->|                        |                         |
  |                       |-- POST /v2/users/login (relay=/measure/123) --> |
  |                       |   (SSO ofcid, ofcdata 포함)                     |
  |                       |                        |<-- SSO 인증 데이터 전달 |
  |                       |                        |-- SSO 검증              |
  |                       |                        |-- JWT 발급              |
  |                       |                        |-- accessToken 쿠키 Set  |
  |                       |                        |-- refreshToken 쿠키 Set |
  |                       |<-- 302 /measure/123 ---|                         |
  |<-- 페이지 렌더링 -----|                        |                         |
```

---

## 관련 설정

### application-{env}.yml

```yaml
sso:
  url: {SSO 로그인 페이지 URL}   # 쿠키 없을 때 리다이렉트할 SSO 주소

app:
  index-url: {프론트엔드 베이스 URL}    # SSO 로그인 성공 후 기본 리다이렉트 (relay 없을 때 fallback)
  email-url: {백엔드 베이스 URL}/api/be/v2/users/email-redirect  # 메일 본문에 삽입되는 링크 베이스
```

| 환경 | sso.url | app.index-url | app.email-url |
|------|---------|---------------|---------------|
| local | `http://sso.lge.com/.../winxAgentless.jsp` | `http://localhost:3000` | `http://localhost:9001/api/be/v2/users/email-redirect` |
| dev   | `http://sso.lge.com/.../winxAgentless.jsp` | `http://13.209.95.3/` | `http://13.209.95.3/api/be/v2/users/email-redirect` |
| stg   | `http://testsso.lge.com/.../winxAgentless.jsp` | `http://10.185.246.9/` | `http://10.185.246.9/api/be/v2/users/email-redirect` |
| qa    | `http://sso.lge.com/.../winxqaAgentless.jsp` | `http://10.185.246.7/` | `http://10.185.246.7/api/be/v2/users/email-redirect` |
| prod  | `http://sso.lge.com/.../winxAgentless.jsp` | `https://winx.lge.com/` | `https://winx.lge.com/api/be/v2/users/email-redirect` |

---

## 관련 파일

| 파일 | 역할 |
|------|------|
| `account/auth/api/EmailRedirectController.java` | 이메일 링크 진입점. 쿠키 검증 후 분기 |
| `account/auth/api/SsoController.java` | SSO 로그인 콜백. relay 파라미터로 원래 페이지 복원 |
| `account/auth/application/JwtCookieAuthenticationFilter.java` | `/v2/users/email-redirect` 인증 필터 제외 |
| `account/auth/application/SsoLoginService.java` | SSO 검증 및 JWT 발급 |

---

## 메일 본문 링크 생성 예시

```java
// app.email-url = "https://winx.lge.com/api/be/v2/users/email-redirect"
String link = emailUrl + "?targetUrl=/measure/" + nodeMeasureId + "/process";
// 결과: https://winx.lge.com/api/be/v2/users/email-redirect?targetUrl=/measure/123/process
```
