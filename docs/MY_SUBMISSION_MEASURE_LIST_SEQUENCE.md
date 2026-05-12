# 나의 Measure 제출 현황 API 시퀀스 (MySubmissionMeasureListController)

## 개요

`GET /api/be/v2/measure-submissions` 하위의 두 API.
로그인한 사용자(Measure Owner)의 제출 현황 목록과 특정 Measure의 실행/수익화 현황을 제공한다.

---

## API 1: 나의 Measure List (제출 현황) 조회

```
GET /v2/measure-submissions/my-measures
```

### 요청 파라미터

| 파라미터 | 필수 | 설명 |
|---|---|---|
| `businessId` | **필수** | 조회할 비즈니스 ID |
| `search` | 선택 | MeasureId 또는 Measure명 포함 검색 |
| `page` | 선택 | 페이지 번호 (0-based, 기본 0) |
| `size` | 선택 | 페이지 크기 (기본 20) |
| `sort` | 선택 | 정렬 조건 (기본 `regDtm,desc`) |
| `measureId` | 선택 | 특정 measure가 있는 페이지로 자동 이동 |
| `targetTrackingId` | 선택 | Tracking ID 기준 페이지 자동 이동 (`measureId` 우선) |
| `year` | 선택 | 조회 연도 필터 |

### 처리 흐름

```
Client → GET /v2/measure-submissions/my-measures
    │
    ▼ MySubmissionMeasureListService.getMySubmissionMeasures()
    │
    ├─ 1. ContextInfoUtil.getContextMemberNoToLong()
    │       → SecurityContext에서 로그인 사용자 ID 추출
    │
    ├─ 2. UserBusinessRoleResolver.findRole(userId, businessId)
    │       → 해당 business 내 사용자 역할 확인
    │       → 역할 없으면 Page.empty() 즉시 반환
    │
    ├─ 3. 페이지 번호 결정
    │   ├─ [measureId 또는 targetTrackingId 있음] → resolveTargetPage()
    │   │       → 해당 measure가 포함된 페이지 번호 역산
    │   │       → 정렬은 regDtm,desc 고정
    │   └─ [없음] → request.getPage() 그대로 사용
    │
    ├─ 4. Measure 목록 조회 (fetchMeasures)
    │   ├─ [PMO / ADMIN 역할] → 비즈니스 내 전체 Measure 조회
    │   └─ [그 외]            → 본인 소유 Measure만 조회
    │       조건: statusCode = START, levelCode ∈ {IL2, IL3, IL4}
    │
    ├─ 5. DeadlineSettingQueryPort.findActiveByBusinessId(businessId)
    │       → 마감일 설정 조회 (결과가 비어 있으면 null)
    │
    └─ 6. 각 Measure DTO → Response 매핑
            ├─ DeadlineDateResolver.resolve(setting)
            │       → 마감일(LocalDateTime) 계산
            │       → setting null: 현월 말일 23:59:59
            │       → isMonthlyRepeat=true: 현재 연월 + 설정 day/time
            │       → isMonthlyRepeat=false: 저장된 year/month/day/time
            └─ MeasureSubmitPolicy.canSubmit(statusCode, levelCode, setting)
                    → 제출 가능 조건 판단 (3가지 모두 충족해야 true)
                    │  ① statusCode = START
                    │  ② levelCode >= IL2
                    │  ③ 현재 시각 < deadline
```

### 응답 (Page\<MySubmissionMeasureItemResponse\>)

| 필드 | 설명 |
|---|---|
| `measureId` | Node Measure ID |
| `trackingId` | Measure 식별 코드 (예: M-0001) |
| `measureName` | Measure 이름 |
| `isSecure` | 보안 Measure 여부 |
| `measureStatus` | 진행 상태명 (Started 등) |
| `isSubmitted` | 제출 완료 여부 |
| `submissionId` | 제출 이력 ID (없으면 null) |
| `comment` | 제출 코멘트 (없으면 null) |
| `deadline` | 마감일시 |
| `canSubmit` | 제출 가능 여부 |

---

## API 2: 실행 현황 (Task 및 Potential) 조회

```
GET /v2/measure-submissions/{measureId}/implementation-status
```

### 요청 파라미터

| 파라미터 | 필수 | 설명 |
|---|---|---|
| `measureId` | **필수** (Path) | 조회할 Measure ID |

### 처리 흐름

```
Client → GET /v2/measure-submissions/{measureId}/implementation-status
    │
    ▼ MySubmissionImplementationStatusService.getImplementationStatus()
    │
    ├─ 1. NodeMeasureQueryPort.findById(measureId)
    │       → Measure 존재 확인 (없으면 MEASURE_NOT_FOUND 예외)
    │
    ├─ 2. MeasureSecurityContentAccessEnsureUseCase
    │         .ensureCurrentUserMayViewMeasureData(businessId, measureId)
    │       → 보안 Measure 접근 권한 확인
    │
    ├─ 3. MeasureSubmissionQueryPort
    │         .findByNodeMeasureIdAndYearAndMonth(measureId, 현재연도, 현재월)
    │       → 이번 달 제출 코멘트 조회 (없으면 null)
    │
    ├─ 4. TaskExecutionQueryUseCase.getTasks(measureId)
    │       → 실행 Task 현황 리스트 조회
    │
    └─ 5. PotentialStatusQueryService.getPotentialStatus(measureId)
            → 수익화 현황(Potential) 5개 행 조회 (아래 상세 참고)
```

#### Potential 현황 조회 상세 (PotentialStatusQueryService)

```
getPotentialStatus(measureId)
    │
    ├─ [PLAN 행]
    │   ├─ MeasurePotentialPlan 조회 (AC0000, AC0051, AC0052 제외)
    │   └─ MeasurePotentialPlanDetail bulk 조회 → year별 월간 금액 합산
    │
    ├─ [ACT/FC 행]
    │   ├─ MeasurePotential 조회 (AC0000, AC0051, AC0052 제외)
    │   └─ MeasurePotentialDetail bulk 조회 → year별 월간 금액 합산
    │
    ├─ [PREVIOUS MONTH 행]
    │   ├─ 전월(prevYear, prevMonth) MeasureSubmission 조회
    │   ├─ 있으면: MeasureSubmissionPotential + Detail → year별 합산
    │   └─ 없으면: referenceYears 기준 0으로 채움
    │
    ├─ [VS PLAN 행]
    │   └─ ACT/FC - PLAN (year별 월간 차액)
    │
    └─ [VS PM 행]
        ├─ PM 실데이터 있음: ACT/FC - PREVIOUS MONTH
        └─ PM 실데이터 없음: 0으로 채움
```

> **N+1 방지**: Plan/Act/FC 모두 ID 목록으로 Detail을 한 번에 bulk 조회.

### 응답 (ImplementationStatusResponse)

| 필드 | 설명 |
|---|---|
| `fetchedAt` | 데이터 조회 일시 (stale 검증용) |
| `comment` | 이번 달 제출 코멘트 (없으면 null) |
| `currency` | 통화 코드 (예: KRW) |
| `tasks` | Task 현황 리스트 (`TaskExecutionItemResponse`) |
| `potentials` | Potential 현황 리스트 — 5개 행: `PLAN` / `ACT_FC` / `PREVIOUS_MONTH` / `VS_PLAN` / `VS_PM` |

---

## 관련 소스 경로

| 역할 | 경로 |
|---|---|
| Controller | `biz/measure/submission/api/MySubmissionMeasureListController.java` |
| API 1 Service | `biz/measure/submission/application/MySubmissionMeasureListService.java` |
| API 2 Service | `biz/measure/submission/application/MySubmissionImplementationStatusService.java` |
| Potential 현황 서비스 | `biz/measure/submission/application/PotentialStatusQueryService.java` |
| 마감일 계산 | `biz/measure/submission/domain/DeadlineDateResolver.java` |
| 제출 가능 정책 | `biz/measure/submission/domain/MeasureSubmitPolicy.java` |
| 요청 DTO | `biz/measure/submission/api/dto/request/MySubmissionMeasureListRequest.java` |
| 응답 DTO (API 1) | `biz/measure/submission/api/dto/response/MySubmissionMeasureItemResponse.java` |
| 응답 DTO (API 2) | `biz/measure/submission/api/dto/response/ImplementationStatusResponse.java` |

---

## 참고사항

1. **역할 분기**: PMO/ADMIN은 business 전체 Measure, 그 외 역할은 본인 소유 Measure만 조회 대상
2. **페이지 자동 이동**: `measureId` 또는 `targetTrackingId` 파라미터를 지정하면 해당 measure가 포함된 페이지 번호를 자동으로 계산하여 응답함 (`measureId` 우선)
3. **제출 가능 조건 3가지**: statusCode=START AND levelCode≥IL2 AND 현재시각<deadline — 하나라도 불충족이면 `canSubmit=false`
4. **Potential 제외 계정**: `AC0000`(합계), `AC0051`(영업외이익), `AC0052`(기타KPIs)는 모든 행에서 제외
5. **보안 Measure**: API 2에서 `MeasureSecurityContentAccessEnsureUseCase`로 접근 권한을 먼저 확인 — 권한 없으면 예외 발생
6. **submission Monitoring 연동**: API 2는 Submission Monitoring 화면에서도 사용 — Comment 전달 가능 여부 추가 확인 필요 (TODO 주석 존재)
