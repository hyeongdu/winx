# Mass Upload — History / Log 설계 정리

> 이 문서는 웹 서비스(일반 API)와 Mass Upload에서 이력·로그가 어떻게 쌓이는지,
> 그리고 두 경로를 일치시키기 위해 어떤 설계 결정을 내렸는지 기록한다.

---

## 1. 핵심 테이블 구조

```
node_measure              — Measure 본체 (레벨·상태·필드 전부)
node_measure_history      — Measure 단위 변경 이력 (change_type_code 기반)
measure_log               — 공통 로그 (target: MEASURE / TASK / POTENTIAL)

measure_task              — Task 본체 (plan 컬럼 + impl 컬럼 공존)
  ├─ plan_start_date / plan_end_date
  └─ start_date / end_date / diff_end_day
measure_task_plan         — Task Plan 별도 테이블 (임시저장 단계)
measure_task_history      — Task 이력 (version 단위 전량 캡처)

measure_potential         — Potential 본체 (impl 축)
measure_potential_plan    — Potential Plan 별도 테이블 (임시저장 단계)
measure_potential_history — Potential 이력 (version 단위)
```

### node_measure_history change_type_code

| 코드 | 이름 | 설명 |
|------|------|------|
| 01 | CREATE | Measure 최초 생성 |
| 02 | UPDATE_INFO | description / freq / customized / assumption 변경 |
| 03 | UPDATE_STAFFING | measure_owner 변경 |
| 04 | CHANGE_LEVEL_STATUS | 레벨 변경 (IL0→IL1 등) |
| 05 | CHANGE_STATUS | 상태 변경 (Ready→START 등) |
| 09 | MOVE_NODE | Initiative 이동 |

---

## 2. 웹 서비스(일반 API) 흐름

### IL0 → IL1 레벨업 (`MeasureLevelUpRequestService`)

```
updateMeasureLevelCode(IL1)
changeLevel(IL1)                    → CHANGE_LEVEL_STATUS 이력 ★
updateMeasureStatusCode(START)      → Ready → START
saveMeasureStatusChangeToHistory()  → CHANGE_STATUS 이력 ★
```

### IL1 → IL2 레벨업

```
updateMeasureLevelCode(IL2)
changeLevel(IL2)                    → CHANGE_LEVEL_STATUS 이력 ★

[requestImplementationDataInput()]
  task_plan → measure_task 복사      → task_history (version=0, is_changed all false)
  potential_plan → measure_potential → potential_history (version=0, is_changed all false)
  node_measure → node_measure_history (version=0)
```

### IL1 임시저장 — IL2 이상 (`NodeMeasureTemporarySaveIL1Service`)

```
[before 스냅샷]  owner / desc / freq / customized / assumption

[공통 저장]
  updateTemporaryForIL1()   → measure 필드 UPDATE
  saveTaskPlans()           → measure_task_plan diff 저장
  savePotentialPlans()      → measure_potential_plan diff 저장

[plan → impl 연동 (IL2+만)]
  updateTaskPlanDatesForIL2()
    plan 변경 감지 → taskPlanDateUpdateUseCase → measure_task 반영 → task_history ★

  updatePotentialPlansForIL2()
    plan 변경 감지 → potentialPlanUpdateUseCase → measure_potential 반영 → potential_history ★

[measure 변경 이력]
  freq / customized / desc / assumption 변경 시 → UPDATE_INFO 이력 ★
```

> **핵심**: plan 테이블 변경이 바로 history에 쌓이지 않는다.
> plan → impl 연동 UseCase를 통해 measure_task / measure_potential이 변경될 때 history가 쌓인다.

---

## 3. History / Log 공통 원칙

### Task History — version 기반 전량 캡처

```
nextTaskVersion() = DB max version + 1 (없으면 0)

version = 0  → baseline
  baseline = newTask 자신 → is_changed_* 전부 false

version > 0  → before vs after 비교
  oldTask 있음 → baseline = oldTask → 변경된 필드만 true
  oldTask 없음 → baseline = toEmptyBaseline() (전부 null) → is_changed_* 전부 true
```

> 변경 없는 task도 **전량 캡처** (is_changed = false로 기록됨).

### Potential History — version 기반

```
nextPotentialVersion() = DB max version + 1 (없으면 0)

version = 0  → baseline
  potentialBaseline = newPotential 자신 → is_changed_* 전부 false

version > 0
  기존 potential 수정 → 변경된 금액 필드만 true
  신규 potential 추가 (isPotentialNew=true)
    → 헤더(accountCode/Name) true
    → 금액: null vs 입력값 → 값 있는 월만 true
```

> **Plan potential**(`measure_potential_plan`)은 history 없음.
> **Impl potential**(`measure_potential`)만 history 기록.

---

## 4. Mass Upload 흐름

### IL2 신규 (New)

```
① CREATE
   NodeMeasureCommandService.create() → IL0으로 생성
   → CREATE 이력 ★

② 레벨 변경 (syncSheetLevelToDb)
   IL2 신규: IL0→IL1→IL2 두 단계 기록
     updateMeasureLevelCode(IL1) + changeLevel(IL1) → CHANGE_LEVEL_STATUS(IL1) ★
     updateMeasureLevelCode(IL2) + changeLevel(IL2) → CHANGE_LEVEL_STATUS(IL2) ★
   IL1 신규: IL0→IL1 한 단계
   IL0 신규: create()가 이미 IL0 → 업데이트 없음

③ 상태 변경
   IL1/IL2 신규: applySheetMeasureStatusThenEnforceByLevelForNewMeasure()
     → 항상 CHANGE_STATUS 이력 ★ (일반 레벨업과 동일 정책)
   IL0 신규: 변경 감지 시에만 CHANGE_STATUS 이력

④ Task (IL2만)
   savePlanColumnsTasks()           → task_history version=0 (is_changed all false, baseline)
   saveImplementationColumnsTasks() → task_history version=1 (impl 필드 null→값 = true)

⑤ Potential (IL2만)
   applyPlanPotentialRows()              → history 없음
   applyImplementationPotentialRows()    → potential_history version=0 (baseline, all false)
```

---

### IL2 기존 (Existing)

```
① MOVE_NODE (사전 처리)
   prepareTreeAndMeasures()
   └─ initiative 이동 감지 시 → node_measure_history INSERT ★

② before 스냅샷 캡처
   owner / desc / freq / customized / assumption / status
   → ⑦ 변경 감지의 기준점

③ Measure 시트 동기화
   ├─ IL0 코어 필드 UPDATE   name / year / owner / legalEntity / dept / currency
   ├─ IL1 필드 UPDATE        description / freq / customized / assumption / OH account
   └─ Status UPDATE

④ Task 저장
   ┌─ Plan 컬럼 저장
   │   measure_task에 planStartDate / planEndDate 반영 (plan 컬럼도 measure_task에 있음)
   │   task_history (version N) — 전량 캡처
   │   변경된 task → is_changed = true / 변경 없는 task → is_changed = false
   │
   └─ Implementation 컬럼 저장
       measure_task에 startDate / endDate / diffEndDay 반영
       task_history (version N+1) — 전량 캡처
       변경된 task → is_changed = true / 변경 없는 task → is_changed = false

⑤ Potential 저장
   ┌─ Plan potential 저장       → history 없음
   └─ Implementation potential 저장
       potential_history (version M)
       기존 account 수정 → 변경된 금액만 is_changed = true
       신규 account 추가 → 헤더 + 금액 전부 is_changed = true

⑥ after 재조회

⑦ 변경 감지 이력 기록 (② before vs ⑥ after)
   owner 변경 시   → UPDATE_STAFFING 이력 ★
   나머지 변경 시  → UPDATE_INFO 이력 ★
   status 변경 시  → CHANGE_STATUS 이력 ★
```

---

## 5. 주요 설계 결정 사항

### IL2 신규 레벨 변경 — 2건 기록
일반 API는 IL0→IL1, IL1→IL2를 각각 별도 레벨업으로 기록한다.
Mass Upload도 이를 맞추기 위해 `syncSheetLevelToDb()`에서 IL2 신규 시
IL1 중간 단계를 거쳐 2건 기록하도록 구현.

### IL1/IL2 신규 CHANGE_STATUS — 항상 기록
일반 레벨업(`requestLevelUp`)이 항상 상태 변경 이력을 남기는 것과 동일.
Mass Upload는 별도 메서드(`applySheetMeasureStatusThenEnforceByLevelForNewMeasure`)로 분리.

### IL2 기존 UPDATE_INFO / UPDATE_STAFFING — before/after 비교
기존 `saveMeasureHistoryIfFirstIl2MassUploadBaseline` (변경 무관 1회 저장) 제거.
`MassUploadIl2ExistingMeasureHistoryRecorder`에서 before/after를 비교해
실제 변경이 있는 경우에만 이력을 기록.

### MOVE_NODE — prepareTreeAndMeasures에서 기록
before 스냅샷 캡처 이전에 이미 완료.
recorder에서 MOVE_NODE를 감지할 수 없으므로 별도 처리하지 않음.

### 기타 KPI (OTHERS_KPIS_CHILD) — 중복 검증
같은 (accountCode + accountName) 조합이 한 요청 내에 두 번 이상 오면 거부.
다른 name 조합(`name_a`, `name_b`)은 각각 별개 항목으로 허용.
기존 항목을 동일 조합으로 한 번 보내는 것은 UPDATE로 처리.

---

## 6. 관련 주요 파일

| 파일 | 역할 |
|------|------|
| `MassUploadMeasureGroupApplyCoordinator` | 신규/기존 분기, before 스냅샷 캡처 |
| `MassUploadIl2MeasureGroupApplyProcessor` | IL2 task/potential 저장 + recorder 호출 |
| `MassUploadIl2ExistingMeasureHistoryRecorder` | UPDATE_STAFFING / UPDATE_INFO 변경 감지 |
| `MassUploadMeasureSheetLevelApplier` | 레벨 변경 (IL2: 2건 기록) |
| `MassUploadApplyMeasureStatusApplier` | 상태 변경 + CHANGE_STATUS 이력 |
| `MassUploadMeasureSheetRowSyncService` | 신규/기존 시트 동기화 진입점 |
| `MassUploadMeasureTaskSaveService` | Task plan/impl 저장 + task_history |
| `MassUploadPotentialExecutionPersistService` | Impl potential 저장 + potential_history |
| `NodeMeasureTemporarySaveIL1Service` | 웹 IL2 임시저장, plan→impl 연동 |
| `TaskImplementationDataFromPlanService` | IL1→IL2 task baseline 생성 |
| `PotentialImplementationDataFromPlanService` | IL1→IL2 potential baseline 생성 |
