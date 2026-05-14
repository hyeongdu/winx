# Node Measure API 인수인계 문서

> **Base URL**: `/api/be/v2/measure/node-measures`  
> **Controller 위치**: `com.lge.winx.biz.measure.nodemeasure.api`

---

## 화면별 API 매핑 요약

| 화면 | 구분 | 메서드 | 엔드포인트 |
|------|------|--------|-----------|
| Measure Process | Query | GET | `/` — Measure 목록 |
| Measure Process | Query | GET | `/{id}` — Measure 상세 |
| Measure Process | Query | GET | `/{id}/specification` — 구체화 섹션 |
| Measure Process | Query | GET | `/{id}/realization` — 수익화 섹션 |
| Measure Process | Command | POST | `/` — Measure 생성 |
| Measure Process | Command | POST | `/attachments/assumptions` — Assumption 첨부파일 업로드 |
| Measure Process | Command | POST | `/save/realization` — Realization 저장 |
| Measure Update | Query | GET | `/{id}/specification/measure` — 구체화 Measure 정보 |
| Measure Update | Query | GET | `/{id}/execution/tasks` — 실행 Task 목록 |
| Measure Update | Query | GET | `/{id}/execution/tasks/history` — 실행 Task 이력 |
| Measure Update | Query | GET | `/{id}/execution/potentials` — 실행 Potential 목록 |
| Measure Update | Query | GET | `/{id}/execution/potentials/history` — 실행 Potential 이력 |
| Measure Update | Query | GET | `/{id}/execution/potentials/history/detail` — Potential 이력 상세 |
| Measure Update | Command | POST | `/save/il2` — Measure IL2(실행) 저장 |
| Measure Update | Command | POST | `/save/execution/tasks` — 실행 Task 저장 |
| Measure Update | Command | POST | `/save/execution/potentials` — 실행 Potential 저장 |

---

## 주요 정책

### Domain 클래스 설명 (`com.lge.winx.biz.measure.nodemeasure.domain`)

#### TrackingIdGenerator (Interface)

Measure의 고유 TrackingId 생성 계약을 정의하는 인터페이스.

- `String generate()` — TrackingId 문자열 반환

#### TrackingIdService (`@Component`, `TrackingIdGenerator` 구현체)

실제 TrackingId 생성 로직을 담당.

- **형식**: `"M"` + 5자리 숫자 (예: `M00001`, `M00050`)
- DB에서 현재 최대 TrackingId를 조회한 뒤 숫자를 파싱해 `+1` 계산
- 중복 발생 시 최대 5회 재시도 (`MAX_RETRIES = 5`), 초과 시 `IllegalStateException`
- 동시 삽입 상황을 고려해 매 시도마다 DB를 재조회

#### PotentialEditablePolicy (정적 유틸 정책 클래스)

`MeasurePotentialDetail`의 특정 연/월 셀이 수정 가능한지 판단하는 도메인 정책.

```
isEditable(detailYear, month, freezing)
    │
    ├─ [freezing == null] 기본 규칙
    │       → 현재 연월(AppClock.today())과 동일한 셀만 true, 나머지는 false
    │
    └─ [freezing 존재] 동결 규칙
            ├─ detail 연월 ≤ freezing 연월 → false (동결됨)
            └─ detail 연월 > freezing 연월 → true  (동결 이후이므로 편집 가능)
```

#### MeasureTaskTrackingPolicy (정적 유틸 정책 클래스)

실행 Task의 다음 `trackingId`(정수)를 계산하는 도메인 정책.

```
nextTrackingId(currentMax)
    ├─ currentMax 존재 → currentMax + 1
    └─ currentMax 없음 (Task 미존재) → 1
```

- `trackingId`는 1부터 시작하는 순차 정수
- 비활성(soft-deleted) Task 포함 전체 최대값 기준으로 계산 (번호 재사용 방지)

---



### Measure Process — Measure 생성

> **구현**: `NodeMeasureCommandService.create()`

1. 현재 로그인 사용자 ID 추출 (ContextInfoUtil)
2. 필수값 검증 (name, businessId, measureOwnerId)
3. 동일 Initiative 내 Measure 이름 중복 검증 → 중복 시 `MEASURE_EXIST` 예외
4. Initiative 컨텍스트 결정
   - initiativeId 없음 → TMP Initiative로 자동 배치
   - initiativeId 있음 → 트리 검증 + PMO/ModuleLeader/Controller/BoardCoach staffing 이관 (measureOwnerId는 요청값 유지)
5. `TrackingIdGenerator.generate()` → 고유 trackingId 생성
6. `UserExistenceUseCase.findById()` → Owner의 departmentCode, legalEntityCode 조회
7. `NodeMeasureCommandPort.save()` → Measure 저장 (초기 level=IL0, status=Ready)
8. `MeasureUnifiedLogUseCase.createMeasureLog()` → 생성 이력 + 통합 로그 적재
9. `MeasureCreatedStatusChangeAlarmNotifyUseCase.notify()` → Measure Owner 알림 적재

---

### Measure Process — Measure 목록 조회

> **구현**: `NodeMeasureListService.getMeasures()`

1. status 코드 유효성 검증
2. keyword 있으면 owner 이름 / 부서명으로 사전 ID 조회
3. `NodeMeasureQueryPort.findAll()` → 필터·페이징 적용 목록 조회
4. Owner 정보 일괄 조회 (이름, 직급, 부서)
5. `MeasureListApprovalInfoUseCase.getApprovalInfo()` → 승인 정보 Map 구성
6. year 파라미터 있으면 연간 Potential 합산 (non-KRW는 환율 적용 후 KRW 변환)
7. `UserBusinessRoleResolver.isPmoOrAdmin()` → canSubmit 권한 판단
8. `NodeMeasureListResponse` 매핑 후 Page 반환

---

### Measure Process — Assumption 첨부파일 업로드

> **구현**: `NodeMeasureAssumptionAttachmentUploadService.upload()`

1. 필수값 검증 (measureId, files 비어있지 않음)
2. `NodeMeasureQueryPort.findById()` → Measure 존재 확인
3. 파일별 `AttachmentCommandUseCase.saveUpload()` → `attachment_type_code=02`(ASSUMPTION_OF_MEASURE)로 저장 후 ID 목록 반환

---

### Measure Process — Realization 저장

> **구현**: `NodeMeasureRealizationSaveService.saveRealization()`

1. Measure 조회 + 활성 여부 확인
2. 레벨 검증 (IL3·IL4만 허용)
3. 상태 검증 (START만 허용)
4. 권한 검증
   - PMO / ADMIN → 허용
   - IL3 + MeasureOwner 본인 → 허용
   - IL4 + 일반 사용자 → 편집 불가
5. `NodeMeasureCommandPort.updateRealizationComment()` → realizationComment 갱신

---

### Measure Process — 수익화 섹션 조회 (`GET /{id}/realization`) — rows type별 계산식

`RealizationSectionResponse.rows`는 `List<RealizationAggregateRowResponse>`이며, 항상 아래 3개 type이 순서대로 반환된다.  
각 row의 `details`는 `List<RealizationYearDetailResponse>` (연도별 Jan~Dec 값 + yearTotal).

> **구현 위치**: `NodeMeasureRealizationService.getRealization()`  
> (`com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureRealizationService`)

#### 공통 — 데이터 소스 및 제외 기준

| 구분 | 엔티티 | 로딩 메서드 |
|------|--------|------------|
| PLAN 데이터 | `MeasurePotentialPlan` → `MeasurePotentialPlanDetail` | `loadPlanDetails(Long measureId)` |
| REALIZATION 데이터 | `MeasurePotential` → `MeasurePotentialDetail` | `loadRealizationDetails(Long measureId)` |

두 소스 모두 `OPERATING_INCOME_EXCLUDED_CODES` (`AC0051`, `AC0052`) 계정을 제외한 뒤 합산.

#### type = `"PLAN"`

```
계산 메서드: sumPlanByYear(List<MeasurePotentialPlanDetail>, Integer year)
    → 해당 연도의 MeasurePotentialPlanDetail 행들을 Jan~Dec 월별 누적 합산
    → MonthlyValues.total() = Jan + Feb + ... + Dec → yearTotal

변환 메서드: toYearDetail(Integer year, MonthlyValues)
    → formatMoney(): setScale(2, HALF_UP).stripTrailingZeros() (숫자 문자열)
```

#### type = `"REALIZATION (ACT / FC)"`

```
계산 메서드: sumRealizationByYear(List<MeasurePotentialDetail>, Integer year)
    → 해당 연도의 MeasurePotentialDetail 행들을 Jan~Dec 월별 누적 합산
    → MonthlyValues.total() = Jan + Feb + ... + Dec → yearTotal

변환 메서드: toYearDetail(Integer year, MonthlyValues)
    → formatMoney(): setScale(2, HALF_UP).stripTrailingZeros() (숫자 문자열)
```

#### type = `"GAP"`

```
계산 메서드: MonthlyValues.subtract(MonthlyValues base)
    → realizationValues.subtract(planValues)
    → 월별 값 = REALIZATION[month] - PLAN[month]
    → yearTotal = REALIZATION 연간 합 - PLAN 연간 합

변환 메서드: toYearDetail(Integer year, MonthlyValues)
    → formatMoney(): setScale(2, HALF_UP).stripTrailingZeros() (숫자 문자열)
```

---

### Measure Update — IL2(실행) 저장

> **구현**: `NodeMeasureIl2SaveService.save()`

1. 필수값 검증 (businessId, measureId) + Measure 조회 + businessId 일치 검증
2. 레벨 검증 (IL2 미만 불가)
3. 권한 검증 (BOARD_COACH 불가 / IL3 이상은 ADMIN·PMO만 가능)
4. `NodeMeasureCommandPort.updateForIL2()` → frequencyCode, customizedCode, description, assumptionOfMeasure 갱신
5. `MeasureHistoryLogSaveUseCase.saveMeasureHistory()` → 변경 이력 저장

---

### Measure Update — 실행 Task 저장

> **구현**: `TaskExecutionSaveService.saveTasks()`

1. Measure 조회 + 레벨(IL2 이상) / 상태(START) 검증
2. 권한 검증 (BOARD_COACH 불가 / IL3 이상은 ADMIN·PMO만 INSERT·DELETE 가능)
3. 저장 전 활성 Task 스냅샷 캡처 (Before)
4. 요청 항목 처리
   - id 없음 → 신규 INSERT (trackingId = max+1 배정)
   - id 있음 → 기존 Task UPDATE
   - 요청에 없는 기존 Task → soft-delete
5. 저장 후 활성 Task 스냅샷 캡처 (After)
6. `NodeMeasureTaskHistoryRecorder.recordHistory()` → Before/After 비교 후 변경분만 이력 저장

---

### Measure Update — 실행 섹션 조회 (`GET /{id}/execution`) — operationIncome / gap 계산

`ExecutionSectionResponse`의 `operationIncome`과 `gap` 두 필드는 연/월별 금액 목록(`List<ExecutionMonthlyAmountResponse>`)이며, 아래와 같이 계산된다.

#### 공통 — 제외 계정 코드 (`OPERATING_INCOME_EXCLUDED_CODES`)

두 필드 모두 아래 계정 코드를 가진 Potential/Plan 행을 계산에서 제외한다.

| 코드 | 설명 |
|------|------|
| `AC0051` | Non-Operating Profit (영업외이익 — 자식 계정) |
| `AC0052` | 기타(KPIs) (자식 계정) |

#### operationIncome

```
1. MeasurePotential (활성) 전체 조회
2. measureAccountCode = OPERATING_INCOME_EXCLUDED_CODES 인 행 제외
3. 남은 Potential들의 MeasurePotentialDetail(월별 금액) 조회
4. year 기준으로 groupBy → Jan~Dec 월별 합산

```

#### gap

```
1. MeasurePotentialPlan (활성) 전체 조회
2. measureAccountCode = OPERATING_INCOME_EXCLUDED_CODES 인 행 제외
3. 남은 Plan들의 MeasurePotentialPlanDetail(월별 금액) 조회
4. year 기준으로 Jan~Dec 월별 합산 (planByYear)

gap[year][month] = operationIncome[year][month] - planByYear[year][month]
    ※ 한쪽에만 연도가 있는 경우 없는 쪽을 0으로 처리
```

> **요약**: `operationIncome` = AC0051·AC0052 제외한 Potential 월별 합계  
> `gap` = operationIncome − PotentialPlan 월별 합계 (동일 제외 기준 적용)

---

### Measure Update — 실행 Potential 저장

> **구현**: `PotentialExecutionSaveService.savePotentials()`

1. Measure 조회 + 레벨 검증 (IL2 이상)
2. 권한 검증 (IL3 이상은 PMO·ADMIN·ModuleController·ModuleLeader·MeasureOwner만 허용)
3. Currency 변경 시 Plan Potential Detail에 환율 재적용
4. 계정 코드 검증 (중간 계정 코드 불가, 요청 내 중복 불가)
5. 저장 전 활성 Potential·Detail 스냅샷 캡처 (Before)
6. 요청 항목 처리
   - id 없음 + 동일 계정 기존 존재 → 기존 Potential에 연도 행 추가
   - id 없음 + 신규 → Potential·Detail INSERT
   - id 있음 → Detail UPDATE 또는 연도 행 추가
   - 요청에 없는 기존 Potential → soft-delete
7. 저장 후 스냅샷 캡처 + 중복 계정 코드 최종 검증 (After)
8. `NodeMeasurePotentialHistoryRecorder.recordHistory()` → Before/After 비교 후 변경분만 이력 저장

---
