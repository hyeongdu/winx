# IAM 권한 승인 동기화 서비스 (IamAuthorityApprovalSyncService)

## 개요

IAM 시스템에서 권한 승인 결과를 `IAM_AUTHORITY_APPROVAL` 테이블에 INSERT하면,
이 서비스가 **스케줄러로 주기적으로 실행**되어 미처리 레코드를 읽고 WINX 내부 권한 테이블에 반영한다.

---

## 전체 흐름

```
[스케줄러] → IamAuthorityApprovalSyncService.execute()
    │
    ├─ 1. IAM_AUTHORITY_APPROVAL 테이블에서
    │       apigwTransferFlag = 'N' 인 레코드 전체 조회
    │
    └─ for each 레코드 → processOne(approval)
            │
            ├─ respReqTypeCd 값으로 Processor 선택
            │       NEW       → NewAuthorityApprovalProcessor
            │       UPDATE    → UpdateAuthorityApprovalProcessor
            │       DELETE    → DeleteAuthorityApprovalProcessor
            │       UNCHANGED → UnchangedAuthorityApprovalProcessor
            │
            ├─ [성공] apigwTransferFlag = 'Y', apigwTransferDate = now
            └─ [실패] apigwErrormsg 에 에러 메시지 기록 (최대 4000자)
```

> **트랜잭션**: 각 Processor는 `@Transactional`이므로 **레코드 1건 = 독립 트랜잭션**.
> 한 건 실패해도 나머지 건에 영향 없음.

---

## Processor별 동작

### NEW — 신규 권한 부여

```
1. ssoId 로 WINX User 조회
   └─ 없으면 IAM 정보로 User 신규 프로비저닝 (SystemUserProvisioningUseCase)
2. SystemUserAuthority 조회 (userCode + refRespOptCd 조건)
   └─ 없으면 신규 생성 / 있으면 기존 행 재사용
3. SystemUserAuthority.useFlag = 'Y' 로 save
4. UserAuthority 도 동일하게 save
```

### UPDATE — 권한 변경

```
1. SystemUserAuthority 조회 → 없으면 IllegalStateException
2. refRespCd(책임 코드) 업데이트, useFlag = 'Y' 로 save
3. UserAuthority 도 동일하게 save
```

### DELETE — 권한 회수

```
1. SystemUserAuthority 조회 → 없으면 IllegalStateException
2. useFlag = 'N' (소프트 삭제), save
3. UserAuthority 도 useFlag = 'N' 으로 save
```

### UNCHANGED — 변경 없음

```
debug 로그만 남기고 종료 (DB 변경 없음)
```

---

## 주요 테이블/엔티티 관계

| 엔티티 | 테이블 | 역할 |
|---|---|---|
| `IamAuthorityApproval` | `IAM_AUTHORITY_APPROVAL` | IAM → WINX 권한 동기화 큐 (외부에서 INSERT) |
| `SystemUserAuthority` | `SYSTEM_USER_AUTHORITY` | WINX 내부 시스템 권한 원장 |
| `UserAuthority` | `USER_AUTHORITY` | WINX 사용자별 권한 매핑 |

---

## 핵심 컬럼 의미 (IAM_AUTHORITY_APPROVAL)

| 컬럼 | 의미 |
|---|---|
| `RESP_REQ_TYPE_CD` | 처리 유형: `NEW` / `UPDATE` / `DELETE` / `UNCHANGED` |
| `APIGW_TRANSFER_FLAG` | `N` = 미처리, `Y` = 처리 완료 |
| `SSO_ID` | 대상 사용자 SSO ID |
| `REF_RESP_CD` | 부여할 Responsibility 코드 |
| `REF_RESP_OPT_CD` | Responsibility Option 코드 (비즈니스 단위 식별자) |
| `APIGW_ERRORMSG` | 실패 시 에러 메시지 기록 |

---

## 스케줄러 설정

### 호출 위치

`scheduler/GlobalScheduler.java` — `iamAuthorityApprovalSync()` 메서드

```java
@Scheduled(
    fixedDelayString  = "${scheduler.global.jobs.iamAuthorityApprovalSync.delay:30000}",
    initialDelayString = "${scheduler.global.jobs.iamAuthorityApprovalSync.initialDelay:10000}"
)
@SchedulerLock(name = "iamAuthorityApprovalSync", lockAtMostFor = "3m", lockAtLeastFor = "5s")
public void iamAuthorityApprovalSync() { ... }
```

- **`fixedDelay`**: 이전 실행이 **완료된 후** 지정 시간 뒤에 다시 실행 (cron과 다름)
- **`initialDelay`**: 서버 기동 후 첫 실행까지 대기 시간
- **ShedLock**: 다중 서버 환경에서 중복 실행 방지 (`lockAtMostFor = 3분`, `lockAtLeastFor = 5초`)

### 프로파일별 yml 설정

| 프로파일 | enabled | delay (fixedDelay) | initialDelay |
|---|---|---|---|
| local | `false` | 30초 (30000ms) | 10초 (10000ms) |
| dev | `false` | 60초 (60000ms) | 10초 (10000ms) |
| qa | **`true`** | 60초 (60000ms) | 10초 (10000ms) |
| stg | `false` | 60초 (60000ms) | 10초 (10000ms) |
| prod-master | `false` | 60초 (60000ms) | 10초 (10000ms) |
| prod-slave | `false` | 60초 (60000ms) | 10초 (10000ms) |

> 현재 **qa 프로파일만 활성화** 상태. prod 전환 시 `enabled: true` 설정 필요.

---

## 관련 소스 경로

| 역할 | 경로 |
|---|---|
| 스케줄러 | `scheduler/GlobalScheduler.java` |
| 서비스 (진입점) | `iam/application/IamAuthorityApprovalSyncService.java` |
| Processor 인터페이스 | `iam/application/IamAuthorityApprovalProcessor.java` |
| NEW 처리 | `iam/application/processor/NewAuthorityApprovalProcessor.java` |
| UPDATE 처리 | `iam/application/processor/UpdateAuthorityApprovalProcessor.java` |
| DELETE 처리 | `iam/application/processor/DeleteAuthorityApprovalProcessor.java` |
| UNCHANGED 처리 | `iam/application/processor/UnchangedAuthorityApprovalProcessor.java` |
| DB 어댑터 | `iam/persistence/adapter/IamAuthorityApprovalAdapter.java` |
| 엔티티 | `iam/persistence/entity/IamAuthorityApproval.java` |

---

## 참고사항

1. **재처리 방식**: 실패한 레코드는 `APIGW_TRANSFER_FLAG = 'N'` 유지 + `APIGW_ERRORMSG` 기록 → 다음 스케줄 실행 시 자동 재시도됨
2. **NEW 시 User 자동 생성**: WINX 계정이 없어도 IAM 정보만으로 자동 프로비저닝 (`SystemUserProvisioningUseCase`)
3. **UPDATE/DELETE 시 대상 없음**: `IllegalStateException` 발생 → 해당 건만 실패 처리, 나머지 계속 진행
4. **Processor 추가**: `IamAuthorityApprovalProcessor` 인터페이스를 구현하고 `@Component` 등록하면 자동으로 주입됨 (Spring이 `List<IamAuthorityApprovalProcessor>` 주입)
