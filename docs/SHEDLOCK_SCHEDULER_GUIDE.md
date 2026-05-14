# ShedLock 분산 스케줄러 가이드

## 개요

WINX 백엔드는 서버1 / 서버2 클러스터 환경에서 운영된다.
스케줄러가 두 서버에서 동시에 실행되는 것을 방지하기 위해 **ShedLock**을 사용한다.
ShedLock은 서버 간 직접 네트워크 통신 없이, **공유 DB 테이블**을 통해 락을 관리한다.

---

## 동작 방식

두 서버가 같은 DB의 `shedlock` 테이블을 바라보며 락을 조율한다.

```
서버1 ──┐
        ├──→ MariaDB (shedlock 테이블)
서버2 ──┘
```

### 실행 흐름

```
스케줄러 실행 시도
    ↓
shedlock 테이블의 lock_until 조회
    ↓
lock_until > 현재시각  →  락 점유 중  →  실행 건너뜀
lock_until < 현재시각  →  락 만료     →  락 획득 후 실행
```

---

## shedlock 테이블

```sql
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL,
    lock_until TIMESTAMP(3) NOT NULL,
    locked_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    locked_by  VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
);
```

### 상태 확인 쿼리

```sql
SELECT * FROM shedlock;
```

| 상태 | lock_until |
|---|---|
| 실행 중 | 현재 시각보다 미래 |
| 완료 / 해제 | 현재 시각보다 과거 |

- 최초 실행 전: row 없음
- 첫 실행 시: INSERT
- 이후 실행마다: UPDATE

---

## 주요 설정값

### `lockAtMostFor` — 최대 락 점유 시간

정상 실행 중에는 실행 완료 시 자동으로 락이 해제된다.
`lockAtMostFor`는 **서버가 비정상 종료됐을 때**를 위한 안전장치다.

```
서버1이 락을 잡고 실행 중
    ↓
서버1 갑자기 다운 (OOM, kill -9 등)
    ↓
락 해제 코드 실행 안 됨 → DB에 락이 남음
    ↓
lockAtMostFor 시간이 지나면 lock_until이 과거가 되어 자동 해제
```

설정 기준: `lockAtMostFor > 스케줄러 최대 처리 예상 시간`

### `lockAtLeastFor` — 최소 락 점유 시간

처리가 너무 빠르게 끝났을 때 다른 서버가 즉시 실행하는 것을 방지한다.

```
서버1 실행 완료 (0.1초)  →  lockAtLeastFor 동안 락 유지
서버2 실행 시도           →  락 잡혀있으므로 대기
```

`fixedDelay`로 실행 간격이 보장되는 단일 서버 내에서는 의미가 없고,
**클러스터 환경에서 거의 동시 실행을 방지**하는 용도다.

---

## 락 획득 내부 원리

### shedlock 테이블 row 생성 시점

서버 부팅 시점이 아닌 **첫 번째 스케줄러 실행 시점**에 INSERT된다.

```
서버 부팅
    ↓
initialDelay 대기
    ↓
첫 실행 시도 → shedlock에 row 없음 → INSERT  ← 이 시점에 생성
    ↓
이후 실행마다 UPDATE
```

### 동시성 처리 방식

SELECT 결과는 힌트일 뿐이고, 실제 락 획득 여부는 **INSERT/UPDATE의 affected rows**로 결정된다.

```
A, B 동시에 SELECT → 둘 다 "실행 가능" 판단 가능  ←  동시성 이슈 있음
    ↓
A, B 동시에 INSERT or UPDATE 시도  ←  DB 원자적 연산
    ↓
DB가 한 번에 하나씩만 처리 (row-level lock)
    ↓
A: 1 row affected  →  락 획득 성공  →  실행
B: 0 row affected  →  락 획득 실패  →  건너뜀
```

UPDATE 시 실행되는 SQL (`JdbcTemplateStorageAccessor` 내부):

```sql
UPDATE shedlock
SET lock_until = :lockUntil,
    locked_at  = :now,
    locked_by  = :lockedBy
WHERE name = :name
AND lock_until <= :now   ← 이 조건이 핵심
```

A가 먼저 UPDATE에 성공하면 `lock_until`이 미래로 바뀌고,
B가 같은 WHERE 조건으로 UPDATE를 시도하면 조건 불만족으로 0 rows affected가 된다.
이 방식 덕분에 애플리케이션 레벨 동시성 처리 없이 DB 원자성만으로 락이 보장된다.

---

## 서버 재시작 시 동작

```
서버 재시작
    ↓
스케줄러 실행 시도 (initialDelay 후)
    ↓
shedlock 테이블 조회
    ↓
정상 종료 후 재시작  →  lock_until이 이미 과거  →  즉시 실행 가능
비정상 종료 후 재시작 →  lock_until이 미래      →  lockAtMostFor 만료까지 대기
```

---

## 현재 설정 (iamAuthorityApprovalSync)

```java
@Scheduled(
    fixedDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.delay:30000}",
    initialDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.initialDelay:10000}"
)
@SchedulerLock(name = "iamAuthorityApprovalSync", lockAtMostFor = "10m", lockAtLeastFor = "5s")
```

| 항목 | 값 | 설명 |
|---|---|---|
| `initialDelay` | 10초 | 서버 시작 후 최초 실행까지 대기 |
| `fixedDelay` | 30초 (local) / 60초 (prod) | 이전 실행 완료 후 다음 실행까지 대기 |
| `lockAtMostFor` | 10분 | 서버 비정상 종료 시 락 자동 해제 시간 |
| `lockAtLeastFor` | 5초 | 최소 락 유지 시간 (동시 실행 방지) |

### 프로파일별 delay 설정

| 프로파일 | delay |
|---|---|
| local | 30,000ms (30초) |
| prod | 60,000ms (60초) |

---

## 현재 상태 (비활성화)

`[BE] shedLock 비활성화` 커밋에서 아래 3곳을 변경하여 ShedLock을 비활성화 상태입니다.

| 위치 | 변경 내용 |
|---|---|
| `build.gradle` | 의존성 2개 주석 처리 |
| `ShedLockConfig.java` | `@Configuration`, `@EnableSchedulerLock`, import, `@Bean` 메서드 전체 주석 처리 |
| `GlobalScheduler.java` | `@SchedulerLock` 어노테이션 완전 제거 (주석이 아닌 삭제 상태) |

---

## ShedLock 재활성화 방법

### 1단계 — `build.gradle` 의존성 주석 해제

`build.gradle`에서 아래 두 줄의 `//` 를 제거한다.

```gradle
// 변경 전
// implementation 'net.javacrumbs.shedlock:shedlock-spring:5.16.0'
// implementation 'net.javacrumbs.shedlock:shedlock-provider-jdbc-template:5.16.0'

// 변경 후
implementation 'net.javacrumbs.shedlock:shedlock-spring:5.16.0'
implementation 'net.javacrumbs.shedlock:shedlock-provider-jdbc-template:5.16.0'
```

### 2단계 — `ShedLockConfig.java` 주석 해제

`src/main/java/com/lge/winx/config/scheduler/ShedLockConfig.java`

모든 `//` 를 제거하여 아래와 같이 복원한다.

```java
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "5m")
public class ShedLockConfig {

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .build()
        );
    }
}
```

> `System.out.println("dataSource = " + dataSource.getClass());` 는 디버그용이므로 제거해도 된다.

### 3단계 — `GlobalScheduler.java` 에 `@SchedulerLock` 어노테이션 추가

`@SchedulerLock` 은 주석이 아닌 **완전히 삭제된 상태**이므로 직접 추가해야 한다.

`src/main/java/com/lge/winx/scheduler/GlobalScheduler.java`

**import 추가** (기존 import 목록 하단에 추가):
```java
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
```

**`iamAuthorityApprovalSync()` 메서드에 어노테이션 추가**:
```java
@Scheduled(
    fixedDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.delay:30000}",
    initialDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.initialDelay:10000}"
)
@SchedulerLock(name = "iamAuthorityApprovalSync", lockAtMostFor = "10m", lockAtLeastFor = "5s")
public void iamAuthorityApprovalSync() {
```

### 4단계 — DB `shedlock` 테이블 확인

```sql
SELECT * FROM shedlock;
```
