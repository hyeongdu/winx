# 로그인 정책

## 개요

로그인은 `ssoBypass` 설정값에 따라 **외부(Bypass)** 와 **내부(SSO)** 두 가지 방식으로 분기된다.

| 구분 | 조건 (`ssoBypass`) | 처리 UseCase |
|------|-------------------|--------------|
| 외부 | `true` | `BypassLoginUseCase` |
| 내부 | `false` | `SsoLoginUseCase` |

환경별 로그인 방식은 아래와 같다.

| 환경 | `ssoBypass` | 로그인 방식 | `cookieSecure` |
|------|------------|------------|---------------|
| local / dev | `true` | Bypass (ID 직접 입력) | `false` |
| stg / qa | `false` | SSO (내부망) | `false` |
| prod | `false` | SSO (내부망) | `true` |

- **API**: `POST /v2/users/login`
- **Controller**: `com.lge.winx.account.auth.api.SsoController`

---

## 외부 로그인 (Bypass)

> `ssoBypass=true` 환경(local/dev)에서 동작. userId를 직접 입력하여 로그인.

- **UseCase**: `com.lge.winx.account.auth.application.port.BypassLoginUseCase`
- **Service**: `com.lge.winx.account.auth.application.BypassLoginService`

### 요청

```
POST /api/be/v2/users/login?userId={userId}
```

| 파라미터 | 필수 | 설명 |
|----------|------|------|
| `userId` | Y | 로그인할 사용자 ID (userCode) |

### 시퀀스

```
Client
  │
  │  POST /v2/users/login?userId={userId}
  ▼
SsoController
  │  ssoBypass=true → bypassLoginUseCase.login(userId)
  ▼
BypassLoginService
  │  1. UserQueryPort.findByUserCode(userId)
  │     └─ 존재하지 않으면 ERROR_ID_INVALID 예외
  │  2. UUID로 sessionId 생성
  │  3. JwtProvider.generateToken(userId, sessionId)       → accessToken
  │  4. JwtProvider.generateRefreshToken(userId, sessionId) → refreshToken
  │  5. LoginResult(accessToken, refreshToken, redirectUrl) 반환
  ▼
SsoController
  │  Set-Cookie: accessToken (HttpOnly, Lax)
  │  Set-Cookie: refreshToken (HttpOnly, Lax)
  └─ HTTP 200 OK
```

### 응답

- HTTP `200 OK`
- 응답 바디 없음
- 토큰은 `Set-Cookie` 헤더로 전달

| 쿠키 | 설명 |
|------|------|
| `accessToken` | JWT Access Token (HttpOnly) |
| `refreshToken` | JWT Refresh Token (HttpOnly) |

### 예외

| 코드 | 설명 |
|------|------|
| `ERROR_ID_INVALID` | 입력한 userId가 DB에 존재하지 않는 경우 |

---

## 내부 로그인 (SSO)

> `ssoBypass=false` 환경(stg, qa, prod - 내부망)에서 동작. LG SSO 서버에서 암호화된 파라미터를 전달받아 인증.

- **UseCase**: `com.lge.winx.account.auth.application.port.SsoLoginUseCase`
- **Service**: `com.lge.winx.account.auth.application.SsoLoginService`

### 요청

LG SSO 서버가 인증 완료 후 아래 파라미터를 포함하여 POST 호출.

```
POST /api/be/v2/users/login?relay={relay}
Content-Type: application/x-www-form-urlencoded

ofcid={ofcid}&ofcdata={ofcdata}
```

| 파라미터 | 전달 방식 | 필수 | 설명 |
|----------|----------|------|------|
| `ofcid` | Form Data | Y | SSO에서 전달된 AES-256 암호화된 사용자 ID |
| `ofcdata` | Form Data | Y | SSO에서 전달된 AES-256 암호화된 사용자 데이터 |
| `relay` | Query Parameter | N | 로그인 성공 후 리다이렉트할 URL (없으면 기본 redirectUrl 사용) |

### 참고 문서

고객사(LG)에서 제공한 SSO 연동 가이드 문서는 아래 구글 공유 드라이브 경로에 위치한다.

```
Google 공유 드라이브 > LG WinX > 999.기타 > LG_SSO > agentless 방식가이드
```

### 의존 라이브러리

SSO 복호화는 Maven Central에 없는 내부망 전용 라이브러리를 사용하며, 프로젝트 `libs/` 폴더에 로컬 jar로 포함되어 있다.

| 파일 | 역할 |
|------|------|
| `CaCrypt-jdk12.jar` | LG SSO AES-256 암복호화 핵심 라이브러리 (`CaCrypt` 클래스 제공) |
| `bcprov-jdk12-130.jar` | Bouncy Castle 암호화 프로바이더 — CaCrypt의 AES-256 처리에 사용 |
| `commons-codec-1.3.jar` | Base64 등 인코딩 유틸 — 암복호화 데이터 처리에 사용 |

### 복호화 구조

| 파라미터 | 복호화 후 형식 | 주요 필드 |
|----------|--------------|----------|
| `ofcdata` | `yyyyMMddHHmmss\|...` / `uid=xxx;employeenumber=xxx;...` | `uid` (ssoId), `employeenumber` (사번), 타임스탬프 |
| `ofcid` | `yyyyMMddHHmmss\|{ssoId}` | 타임스탬프, ssoId (ssoHeaderId) |

### 시퀀스

```
LG SSO 서버
  │
  │  POST /v2/users/login?relay={url}
  │  [Form Data] ofcid={enc}&ofcdata={enc}
  ▼
SsoController
  │  ssoBypass=false → ssoLoginUseCase.login(ofcid, ofcdata)
  ▼
SsoLoginService.decrypt()
  │  1. CaCrypt.AES_256_MODE로 ofcdata, ofcid 각각 복호화
  │  2. 타임스탬프 유효성 검증 (현재 시각 기준 5분 이내)
  │     └─ 초과 시 errorMessage = "시간이 유효하지 않습니다."
  │  3. ofcdata에서 uid(ssoId), employeenumber(사번) 파싱
  │  4. ofcid에서 ssoHeaderId 파싱
  ▼
SsoLoginService.login()
  │  5. ssoHeaderId == ssoId 일치 여부 확인
  │     └─ 불일치 또는 errorMessage 존재 시 RuntimeException
  │  6. UserQueryPort.findByUserCode(ssoId)
  │     └─ 미등록 사용자 → GuestUser.GUEST subject 사용
  │  7. UUID로 sessionId 생성
  │  8. JwtProvider.generateToken(subject, sessionId, {ssoId})       → accessToken
  │  9. JwtProvider.generateRefreshToken(subject, sessionId, {ssoId}) → refreshToken
  │  10. LoginResult(accessToken, refreshToken, redirectUrl) 반환
  ▼
SsoController
  │  Set-Cookie: accessToken (HttpOnly, Lax)
  │  Set-Cookie: refreshToken (HttpOnly, Lax)
  │  Location: relay 파라미터 or result.redirectUrl()
  └─ HTTP 302 Found
```

### 응답 (성공)

- HTTP `302 Found`
- 응답 바디 없음
- 토큰은 `Set-Cookie` 헤더로 전달, `Location` 헤더로 리다이렉트

| 쿠키 | 설명 |
|------|------|
| `accessToken` | JWT Access Token (HttpOnly), extra claim: `ssoId` |
| `refreshToken` | JWT Refresh Token (HttpOnly), extra claim: `ssoId` |

### 응답 (실패)

- HTTP `302 Found`
- `Location: /api/be/?error={URL인코딩된 에러 메시지}`

### 예외

| 조건 | 메시지 |
|------|--------|
| 타임스탬프 파싱 실패 | `SSO time parse error` |
| 타임스탬프 5분 초과 | `시간이 유효하지 않습니다.` |
| ofcid/ofcdata 복호화 실패 | `SSO parsing error` |
| ssoHeaderId ≠ ssoId | `사용자가 동일하지 않습니다.` |

> 미등록 사용자는 예외 없이 Guest 권한으로 JWT 발급됨에 주의.

---

## 쿠키 설정

로그인 성공 시 발급되는 `accessToken` / `refreshToken` 쿠키는 아래 속성으로 설정된다.

| 속성 | 값 | 의미 |
|------|----|------|
| `HttpOnly` | `true` | JavaScript(`document.cookie`)에서 쿠키에 접근 불가. XSS 공격으로 토큰이 탈취되는 것을 방지. |
| `Secure` | `true` | HTTPS 연결에서만 쿠키를 전송. HTTP 평문 통신에서는 전달되지 않아 도청을 방지. |
| `SameSite` | `Lax` | 같은 사이트 요청에는 항상 쿠키를 전송하고, 외부 사이트에서의 크로스 사이트 요청은 최상위 레벨 GET 탐색(링크 클릭 등)에만 허용. POST 등 크로스 사이트 요청에는 전송되지 않아 CSRF 공격을 방지. |
| `Path` | `/` | 서버의 모든 경로에서 쿠키 유효. |

> `cookieSecure` 값은 환경별 설정(`${sso.cookie-secure}`)으로 제어되며, 환경별 적용은 아래와 같다.

| 환경 | `cookieSecure` | 비고 |
|------|---------------|------|
| local / dev | `false` | HTTP 환경에서도 쿠키 전달 가능 |
| stg / qa | `false` | 내부망이나 HTTP 환경 대응 |
| prod | `true` | HTTPS에서만 쿠키 전달, 보안 강제 적용 |

### JWT 토큰 만료 시간

모든 환경에서 기본값은 동일하며, 환경 변수로 재정의 가능하다.

| 토큰 | 환경 변수 | 기본값 | 만료 시간 |
|------|----------|--------|----------|
| `accessToken` | `JWT_EXPIRATION` | `3600000` ms | **1시간** |
| `refreshToken` | `JWT_REFRESH_EXPIRATION` | `604800000` ms | **7일** |

> ⚠️ **잠재적 보안 이슈**: `jwt.secret` 기본값이 평문 문자열(`dev-server-secret-key-...`)로 하드코딩되어 있다. prod 환경에서는 반드시 `JWT_SECRET` 환경 변수를 통해 충분한 길이의 랜덤 문자열로 교체해야 한다. 기본값이 그대로 사용될 경우 서명 위조가 가능하다.

---

## 로그인 이후 인증 흐름

로그인 후 모든 API 요청은 `JwtCookieAuthenticationFilter`(`OncePerRequestFilter`)를 통해 인증된다.

- **Filter**: `com.lge.winx.account.auth.application.JwtCookieAuthenticationFilter`

### 인증 제외 경로 (필터 스킵)

아래 경로는 토큰 없이 접근 가능하다.

| 경로 | 설명 |
|------|------|
| `OPTIONS *` | CORS Preflight 요청 |
| `/v2/users/login` | 로그인 |
| `/v2/users/token/refresh` | 토큰 갱신 |
| `/v1/users/login`, `/v1/users/refresh` | 구버전 로그인/갱신 |
| `/v1/health` | 헬스체크 |
| `/v2/mail/email-redirect` | 메일 리다이렉트 |
| `/swagger-ui/**`, `/v3/api-docs/**` | Swagger |

### 인증 처리 시퀀스

```
Client
  │
  │  GET /v1/... (API 요청)
  │  Cookie: accessToken={token}
  ▼
JwtCookieAuthenticationFilter
  │  1. 인증 제외 경로 여부 확인 → 해당 시 필터 스킵
  │  2. 쿠키에서 accessToken 추출
  │     └─ 없으면 401 (인증 정보가 없습니다)
  │  3. 토큰 만료 여부 확인
  │     └─ 만료 시 401 (토큰이 만료되었습니다)
  │  4. 토큰에서 userId, sessionId, ssoId 추출
  │  5. SecurityContextHolder에 인증 정보 설정 (ROLE_USER)
  │  6. request attribute에 userId, sessionId, ssoId 저장
  ▼
Controller / Service
  │  ContextInfoUtil.getContextMemberNoToLong() 으로 현재 사용자 조회
  └─ 비즈니스 로직 처리
```

### 인증 실패 응답

```json
HTTP 401 Unauthorized
Content-Type: application/json

{"error": "{메시지}", "message": "{메시지}"}
```

| 상황 | 메시지 |
|------|--------|
| 쿠키에 토큰 없음 | `인증 정보가 없습니다. 다시 로그인해주세요.` |
| 토큰 만료 | `토큰이 만료되었습니다. 다시 로그인해주세요.` |
| 토큰 형식 오류 | `유효하지 않은 토큰입니다. 다시 로그인해주세요.` |
| 서명 불일치 | `토큰 서명이 유효하지 않습니다. 다시 로그인해주세요.` |
| 기타 오류 | `인증 처리 중 오류가 발생했습니다. 다시 로그인해주세요.` |

---

## Guest 로그인 (local/dev 전용)

- **API**: `POST /v2/users/login/guest`
- local/dev 환경에서만 허용. 그 외 환경에서는 `UNSUPPORTED_LOGIN_PROCESS` 예외 발생.
- 고정된 GuestUser subject로 JWT 발급.

## Token Refresh

- **API**: `POST /v2/users/token/refresh`
- **UseCase**: `com.lge.winx.account.auth.application.port.TokenRefreshUseCase`
- **Service**: `com.lge.winx.account.auth.application.TokenRefreshService`

### 시퀀스

```
Client
  │
  │  POST /v2/users/token/refresh
  │  Cookie: refreshToken={token}
  ▼
SsoController
  │  tokenRefreshUseCase.refresh(refreshToken)
  ▼
TokenRefreshService
  │  1. refreshToken 만료 여부 확인
  │     └─ 만료 시 UNAUTHORIZED 예외
  │  2. refreshToken에서 userId 추출
  │  3. UUID로 새 sessionId 생성
  │  4. JwtProvider.generateToken(userId, sessionId)        → 새 accessToken
  │  5. JwtProvider.generateRefreshToken(userId, sessionId) → 새 refreshToken
  ▼
SsoController (성공)
  │  Set-Cookie: accessToken (갱신)
  │  Set-Cookie: refreshToken (갱신)
  └─ HTTP 200 OK

SsoController (실패 - local/dev)
  └─ UNAUTHORIZED 예외 그대로 전파

SsoController (실패 - stg/qa/prod)
  └─ HTTP 302 → SSO URL로 리다이렉트 (재로그인 유도)
```

> refreshToken 만료 시 SSO 환경(stg/qa/prod)에서는 자동으로 SSO 로그인 페이지로 이동한다.

> ⚠️ **잠재적 버그**: 현재 `TokenRefreshService`는 accessToken 재발급 시 refreshToken도 함께 새로 발급하고 있다. 일반적인 보안 정책상 refreshToken은 최초 로그인 시에만 발급되어야 하며, Token Refresh 시에는 accessToken만 재발급해야 한다. refreshToken을 매번 갱신하면 refreshToken의 만료 기간이 사실상 무한히 연장되어 세션 탈취 시 피해 범위가 커질 수 있다.
