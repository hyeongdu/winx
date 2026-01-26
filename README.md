# pb.lge.winx.be

LG WINX Backend Server (Spring Boot)

## 기술 스택

- Java 21
- Spring Boot 3.5.8
- Spring Data JPA
- MariaDB (프로덕션)
- H2 Database (개발용)

## 실행 방법

```bash
# Gradle 빌드
./gradlew clean build

# 애플리케이션 실행
./gradlew bootRun
```

서버는 `http://localhost:9001/api/be`에서 실행됩니다.

## 환경 변수 설정

### 필수 환경 변수

**JWT_SECRET** (프로덕션 환경 필수)
- JWT 토큰 서명에 사용되는 비밀 키
- 최소 32바이트(256비트) 이상의 랜덤 문자열이어야 합니다
- 개발 환경에서는 기본값이 사용되지만, 프로덕션 환경에서는 반드시 설정해야 합니다

```bash
# Linux/Mac
export JWT_SECRET=$(openssl rand -base64 32)

# Windows (PowerShell)
$env:JWT_SECRET = [Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))

# 또는 직접 설정 (최소 32자 이상의 랜덤 문자열)
export JWT_SECRET="your-very-long-random-secret-key-minimum-32-characters"
```

**JWT_EXPIRATION** (선택)
- JWT 토큰 만료 시간 (밀리초 단위)
- 기본값: 600000 (10분)

```bash
export JWT_EXPIRATION=600000
```

### 환경 변수 설정 파일

프로덕션 환경에서는 환경 변수를 설정 파일로 관리하는 것을 권장합니다:

```bash
# .env 파일 생성 (버전 관리에 포함하지 않음)
echo "JWT_SECRET=$(openssl rand -base64 32)" > .env
echo "JWT_EXPIRATION=600000" >> .env

# 환경 변수 로드
source .env
```

## API 엔드포인트

- `GET /api/health` - 헬스 체크

## 개발 환경

- H2 Console: `http://localhost:8080/h2-console`
