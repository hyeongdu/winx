# Mass Upload Apply 로직 분석

## 1. 전체 구조

```
massupload/application/apply/
├── MassUploadApplyExecutor.java                       ← REQUIRES_NEW 트랜잭션 래퍼
├── MassUploadApplyService.java                        ← 4단계 오케스트레이터
├── MassUploadMeasureGroupApplyCoordinator.java        ← 기존/신규 분기 + 레벨 라우터
├── MassUploadMeasureSheetRowSyncService.java          ← Sheet Sync 조율
├── MassUploadIl0MeasureGroupApplyProcessor.java       ← IL0 Task/Potential 처리
├── MassUploadIl1MeasureGroupApplyProcessor.java       ← IL1 Task/Potential 처리
├── MassUploadIl2MeasureGroupApplyProcessor.java       ← IL2 Task/Potential 처리
└── MassUploadIl2ExistingMeasureHistoryRecorder.java   ← IL2 기존 변경 이력 기록
```

---

## 2. 기존(Existing.) vs 신규(New.) Measure 분기

`MassUploadMeasureGroupApplyCoordinator`에서 분기 결정

| 구분 | 판단 기준 | 진입 메서드 |
|------|-----------|------------|
| 기존 | Measure ID 존재 | `applyExistingMeasureGroup()` |
| 신규 | Mapping Code만 존재 | `applyNewMeasureGroup()` |

### 기존 Measure 처리 흐름

```
applyExistingMeasureGroup()
  ├─ DB에서 Measure 로드 (trackingId 기준) → before 스냅샷 확보
  ├─ DB의 measure_level_code로 프로세서 선택
  ├─ MassUploadMeasureSheetRowSyncService.syncExistingMeasureSheet()
  │   ├─ IL0  → MassUploadIl0MeasureSheetUpdateApplier (UPDATE)
  │   └─ IL1/2 → MassUploadIl1Il2MeasureSheetUpdateApplier (UPDATE)
  │       └─ MassUploadApplyMeasureStatusApplier  ← 상태 변경 시 CHANGE_STATUS 이력 기록
  └─ processor.applyForExistingMeasure(before)  ← Task/Potential 처리 + 이력 기록 (IL2)
```

### 신규 Measure 처리 흐름

```
applyNewMeasureGroup()
  ├─ MassUploadMeasureApplyService.applyMeasureCreate()
  │   └─ NodeMeasureCommandUseCase.create() → Measure ID 발급
  ├─ mappingCode → trackingId 매핑 저장 (응답용)
  ├─ DB refresh
  ├─ 시트 Implementation Level로 프로세서 선택
  ├─ MassUploadMeasureSheetRowSyncService.syncAfterNewMeasureCreate()
  │   ├─ MassUploadMeasureIl0FieldsApplier   ← IL0 임시 필드 적용
  │   ├─ MassUploadMeasureIl1FieldsApplier   ← IL1 임시 필드 적용
  │   ├─ MassUploadMeasureSheetLevelApplier  ← measure_level_code 업데이트
  │   │   └─ IL1/IL2이면 levelChangedLog() 호출 ← 레벨 히스토리 기록
  │   └─ MassUploadApplyMeasureStatusApplier ← 상태 적용
  ├─ DB refresh
  └─ processor.applyAfterNewMeasure()  ← Task/Potential 처리
```

### 기존 vs 신규 비교

| 항목 | 기존 | 신규 |
|------|------|------|
| Measure 처리 | UPDATE | CREATE → 임시 필드 순차 적용 |
| 프로세서 선택 기준 | DB `measure_level_code` | 시트 Implementation Level |
| Sheet Sync | `syncExistingMeasureSheet()` | `syncAfterNewMeasureCreate()` |
| 레벨 히스토리 | 기록 안 함 | IL1/IL2 생성 시 `levelChangedLog()` |
| before 스냅샷 | 코디네이터에서 sync 전 캡처 후 processor에 전달 | 없음 (신규) |

---

## 3. 레벨별 Apply 로직

### IL0 — `MassUploadIl0MeasureGroupApplyProcessor`

```
applyForExistingMeasure() / applyAfterNewMeasure()
  └─ Task/Potential 미지원 — 로그만 남기고 종료
```

> 제품 정책상 IL0는 Measure Upload 시트만 Mass Upload 대상

---

### IL1 — `MassUploadIl1MeasureGroupApplyProcessor`

```
applyTaskThenPotential()
  ├─ DB에서 Measure reload (기존 Measure의 경우)
  ├─ MassUploadTaskPlanApplyService.applyPlanTableOnlyRows()
  │   └─ measure_task_plan 테이블만 저장
  │       ※ measure_task 엔티티 없음, 히스토리 없음
  └─ MassUploadPotentialPlanApplyService.applyPotentialRows()
      └─ Plan 금액 컬럼만 합산 저장
```

---

### IL2 — `MassUploadIl2MeasureGroupApplyProcessor`

```
applyTaskThenPotential(before)
  ├─ DB에서 Measure reload (기존 Measure의 경우)
  ├─ MassUploadTaskPlanApplyService.applyTaskRows()           ← Plan 단계
  │   └─ savePlanColumnsTasks()
  │       ├─ measure_task plan 컬럼 저장 (plan_start_date / plan_end_date)
  │       ├─ 신규 task: startDate=planStart, endDate=planEnd, diffEndDay=0  ← plan→impl 초기화
  │       ├─ measure_task_plan 동기화
  │       └─ 항상 task_history 전량 캡처 (version N)
  │
  ├─ MassUploadTaskImplementationApplyService.applyTaskRows() ← Impl 단계
  │   └─ saveImplementationColumnsTasks()
  │       ├─ measure_task impl 컬럼 저장 (start_date / end_date / diff_end_day)
  │       ├─ Act/FC 날짜 null이면 기존 DB 값 유지 (partial update)
  │       ├─ diff_end_day = Act/FC 종료 − Plan 종료 재계산
  │       ├─ measure_task_plan 동기화
  │       └─ 변경 있을 때만 task_history 전량 캡처 (version N+1)  ← isAnyTaskChanged 체크
  │
  ├─ MassUploadPotentialPlanApplyService.applyPotentialRows()
  │   └─ measure_potential_plan 저장 (history 없음)
  │
  ├─ MassUploadPotentialImplementationApplyService.applyPotentialRows()
  │   └─ MassUploadPotentialExecutionPersistService.savePotentialsForMassUpload()
  │       ├─ measure_potential / measure_potential_detail 저장
  │       └─ 변경 있을 때만 potential_history 기록  ← isAnyPotentialChanged 체크
  │
  └─ [기존 경로만] DB refresh → MassUploadIl2ExistingMeasureHistoryRecorder.record(before, after)
```

#### Task 신규 생성 시 plan→impl 초기화 정책

```
savePlanColumnsTasks() — 신규 task (task.getId() == null):
  setPlanStartDate(planStart)
  setPlanEndDate(planEnd)
  setStartDate(planStart)   ← impl도 plan과 같은 값으로 초기화
  setEndDate(planEnd)       ← impl도 plan과 같은 값으로 초기화
  setDiffEndDay(0)          ← baseline
```

> impl은 별도 담당자가 `TaskExecutionSaveService`(웹)로 변경.
> Mass Upload impl 단계에서 Act/FC가 비어 있으면 기존 값(plan 초기화 값) 유지.

#### `MassUploadIl2ExistingMeasureHistoryRecorder.record()` 처리 순서

before(sync 전 스냅샷) × after(task/potential 완료 후 최종 상태) 비교:

```
1. UPDATE_STAFFING — measureOwnerId 변경 시
                    → saveChangeRecord (measure_log 미적재)

2. UPDATE_INFO     — 4개 필드(description/frequency/customized/assumption) 중 1개라도 변경 시
                    → updateMeasureInfoLogWithVersion (measure_log + version max+1)

※ CHANGE_STATUS — MassUploadApplyMeasureStatusApplier.applySheetMeasureStatusThenEnforceByLevel()
                  에서 sync 단계에 이미 기록 → 여기서는 생략
※ MOVE_NODE     — MassUploadApplyService.prepareTreeAndMeasures()
                  에서 before 캡처 전 이미 기록 → 여기서는 감지 불가
```

---

### 레벨별 × 기존/신규 상세 비교

> ✓ = 저장됨 / ✗ = 저장 안 됨 / 조건부 = 변경 감지 시에만

| 항목 | IL0<br>기존 | IL0<br>신규 | IL1<br>기존 | IL1<br>신규 | IL2<br>기존 | IL2<br>신규 |
|------|:-----------:|:-----------:|:-----------:|:-----------:|:-----------:|:-----------:|
| **measure history**<br>`node_measure_history` | 조건부<br>*(Initiative 변경 시만)* | ✓ | 조건부<br>*(Initiative 변경 시만)* | ✓ | 조건부<br>*(MOVE_NODE·UPDATE_STAFFING·UPDATE_INFO·CHANGE_STATUS 각각 변경 시만)* | ✓ |
| **task plan**<br>`measure_task_plan` | ✗ | ✗ | ✓ | ✓ | ✓ | ✓ |
| **task**<br>`measure_task` | ✗ | ✗ | ✗ | ✗ | ✓ | ✓ |
| **task history**<br>`measure_task_history` | ✗ | ✗ | ✗ | ✗ | 조건부<br>*(plan 단계: 항상 / impl 단계: 변경 시만)* | 조건부<br>*(plan 단계: 항상 / impl 단계: 변경 시만)* |
| **potential**<br>`measure_potential` | ✗ | ✗ | ✗ | ✗ | ✓ | ✓ |
| **potential plan**<br>`measure_potential_plan` | ✗ | ✗ | ✓ | ✓ | ✓ | ✓ |
| **potential history**<br>`measure_potential_history` | ✗ | ✗ | ✗ | ✗ | 조건부<br>*(변경 시만)* | 조건부<br>*(변경 시만)* |
| **measure log**<br>`measure_log` | ✗ | ✓ | ✗ | ✓ | 조건부<br>*(UPDATE_INFO 변경 시)* | ✓ |

---

### 히스토리 / 로그 상세 — 기존/신규 × 레벨별

---

#### IL0 — 기존 (Existing)

기본적으로 Measure UPDATE만 수행, Task/Potential 미지원.

단, **Initiative(노드)가 변경**된 경우 `prepareTreeAndMeasures()` → `moveMeasureToInitiative()` 내에서 아래 이력이 추가 기록됨.

| 순서 | 테이블 | changeType | version | 비고 |
|------|--------|-----------|---------|------|
| 1 | `node_measure_history` | `MOVE_NODE` | `null` | **`measure_log` 미적재** |

---

#### IL0 — 신규 (New)

`NodeMeasureCommandService.create()` → `measureUnifiedLogUseCase.createMeasureLog()` → `MeasureCreateHistoryConverter` 사용.

| 순서 | 테이블 | changeType | logType | version |
|------|--------|-----------|---------|---------|
| 1 | `node_measure_history`<br>`measure_log` | `CREATE` (`01`) | `MEASURE_CREATE` (`01`) | `null` |

---

#### IL1 — 기존 (Existing)

`measure_task_plan` / `measure_potential_plan` 저장만 수행. Measure 이력 없음.

단, **Initiative(노드)가 변경**된 경우 MOVE_NODE 이력 추가 기록됨. (IL0 기존과 동일 패턴)

| 순서 | 테이블 | changeType | version | 비고 |
|------|--------|-----------|---------|------|
| 1 | `node_measure_history` | `MOVE_NODE` | `null` | **`measure_log` 미적재** |

---

#### IL1 — 신규 (New)

| 순서 | 테이블 | changeType | logType | version | 조건 |
|------|--------|-----------|---------|---------|------|
| 1 | `node_measure_history`<br>`measure_log` | `CREATE` (`01`) | `MEASURE_CREATE` (`01`) | `null` | 항상 |
| 2 | `node_measure_history`<br>`measure_log` | `CHANGE_LEVEL_STATUS` (`04`) | `LEVEL_CHANGED` (`06`) | `null` | 항상 (IL0→IL1) |
| 3 | `node_measure_history`<br>`measure_log` | `CHANGE_STATUS` (`05`) | `MEASURE_STATUS_CHANGE` (`05`) | `null` | **조건부** — 시트 Status 셀이 초기값과 다를 때만 |

---

#### IL2 — 기존 (Existing)

| 순서 | 테이블 | changeType / logType | version | 조건 |
|------|--------|----------------------|---------|------|
| 1 | `node_measure_history` | `MOVE_NODE` | `null` | Initiative 변경 시만 (`prepareTreeAndMeasures`에서 기록) |
| 2 | `node_measure_history`<br>`measure_log` | `CHANGE_STATUS` | `null` | 상태 변경 시만 (sync 단계) |
| 3 | `node_measure_history` | `UPDATE_STAFFING` | `null` | measure_owner 변경 시만 (`measure_log` 미적재) |
| 4 | `node_measure_history`<br>`measure_log` | `UPDATE_INFO` / `MEASURE_UPDATE_INFO` | `max+1` | 4개 필드 중 1개라도 변경 시만 |
| 5 | `measure_task_history`<br>`measure_log` | `TASK_CREATE` / `TASK_UPDATE` | `N` (plan 단계, 항상) | 시트에 task rows 있으면 항상 |
| 6 | `measure_task_history`<br>`measure_log` | `TASK_UPDATE` | `N+1` (impl 단계, 조건부) | **impl 변경 있을 때만** (`isAnyTaskChanged`) |
| 7 | `measure_potential_history`<br>`measure_log` | `POTENTIAL_CREATE` / `POTENTIAL_UPDATE` | `M` (조건부) | **potential/detail 변경 있을 때만** (`isAnyPotentialChanged`) |

> **이력 기록 원칙**: 변경이 없는 항목은 스킵. 각 항목은 독립적으로 감지·기록됨.

---

#### IL2 — 신규 (New)

| 순서 | 테이블 | changeType / logType | version | 조건 |
|------|--------|----------------------|---------|------|
| 1 | `node_measure_history`<br>`measure_log` | `CREATE` / `MEASURE_CREATE` | `null` | 항상 |
| 2 | `node_measure_history`<br>`measure_log` | `CHANGE_LEVEL_STATUS` / `LEVEL_CHANGED` | `null` | 항상 (IL0→IL1, IL1→IL2 2건) |
| 3 | `node_measure_history`<br>`measure_log` | `CHANGE_STATUS` | `null` | 항상 (신규 IL2는 항상 기록) |
| 4 | `measure_task_history`<br>`measure_log` | `TASK_CREATE` | `0` (plan 단계) | 시트에 task rows 있으면 항상 |
| 5 | `measure_task_history`<br>`measure_log` | `TASK_UPDATE` | `1` (impl 단계, 조건부) | **impl 변경 있을 때만** (`isAnyTaskChanged`) |
| 6 | `measure_potential_history`<br>`measure_log` | `POTENTIAL_CREATE` | `0` (조건부) | **potential 변경 있을 때만** (`isAnyPotentialChanged`) |

---

#### Task History version 흐름 (IL2 기존)

```
[Plan 단계] savePlanColumnsTasks()
  before 스냅샷 → plan 컬럼 저장 → after 스냅샷
  → task_history version N (항상 기록)
    - 신규 task: oldTask=null → is_changed 전부 true
    - 기존 task: plan 날짜 변경 여부 비교

[Impl 단계] saveImplementationColumnsTasks()
  before 스냅샷 (plan 단계 반영 후) → impl 컬럼 저장 → after 스냅샷
  → isAnyTaskChanged() → true일 때만 task_history version N+1 기록
    - startDate / endDate / diffEndDay 변경 여부 비교
    - Act/FC 날짜 null → 기존 DB 값 유지 (partial update)
```

---

#### Potential History version 흐름 (IL2 기존)

```
[Plan 단계] applyPlanPotentialRows()
  → measure_potential_plan 저장만 (history 없음)

[Impl 단계] savePotentialsForMassUpload()
  before 스냅샷 → potential/detail 저장 → after 스냅샷
  → isAnyPotentialChanged() → true일 때만 potential_history version M 기록
    - 신규 potential: oldPotential 없음 → true
    - 신규 detail: oldDetail 없음 → true
    - 금액 변경: Jan~Dec / totalAmount compareTo 비교
```

---

## 4. History & Measure Log 구조

### 저장 계층

```
MeasureHistoryLogSaveUseCase (facade)
  └─ MeasureUnifiedLogOrchestrator (핵심 오케스트레이터)
      ├─ nodeMeasureHistoryCommandPort  → node_measure_history 저장
      └─ measureLogCommandPort          → measure_log 저장 (같은 트랜잭션)
```

### MeasureUnifiedLogUseCase 주요 메서드

| 메서드 | 버전 관리 | 저장 대상 | 사용 시점 |
|--------|-----------|-----------|-----------|
| `createMeasureLog()` | 자동 채번 | history + log | Measure 최초 생성 |
| `createMeasureInfoLog()` | - | history + log | Version 0 스냅샷 |
| `updateMeasureInfoLogWithVersion()` | max+1 | history + log | 버전 증가 필드 변경 |
| `updateMeasureInfoLogWithoutVersion()` | null | history + log | 버전 미관리 변경 |
| `levelChangedLog()` | - | history + log | 레벨 업 시 |
| `changeMeasureStatusLog()` | - | history + log | 상태 변경 시 |

### 버전 증가 트리거 조건

`MeasureHistoryLogSaveService.isVersionManagedUpdate()` 판단:

```java
isChangedDescription           // 설명(Description) 변경
|| isChangedMeasureFrequencyCode    // 빈도(Frequency) 변경
|| isChangedMeasureCustomizedCode   // Customized 변경
|| isChangedAssumptionOfMeasure     // 가정(Assumption) 변경
```

위 조건 해당 시 → `updateMeasureInfoLogWithVersion()` (버전 증가)
미해당 시 → `updateMeasureInfoLogWithoutVersion()` (버전 null)

---

## 5. Mass Upload에서 History가 기록되는 시점

### 신규 Measure 생성 — 레벨 히스토리

```
syncSheetLevelToDb()
  └─ IL1 또는 IL2이면
      └─ measureLevelChangeHistoryUseCase.changeLevel()
          └─ levelChangedLog() → node_measure_history + measure_log 저장
```

### 상태 변경 — 기존/신규 공통

```
applySheetMeasureStatusThenEnforceByLevel()
  ├─ 시트 Status 셀 → DB 반영
  ├─ 레벨 규칙으로 보정 (IL0 → Ready 강제, IL4 미만 Completed → START 강제)
  └─ statusBefore ≠ statusAfter → changeMeasureStatusLog() 호출
      └─ node_measure_history (CHANGE_STATUS) + measure_log 저장
```

### MOVE_NODE — `prepareTreeAndMeasures`에서 선처리

```
prepareTreeAndMeasures()
  └─ initiative 불일치 시 moveMeasureToInitiative()
      └─ node_measure_history (MOVE_NODE) 저장 (measure_log 미적재)
         ※ before 스냅샷 캡처 이전에 실행 → recorder에서 감지 불가
```

### IL2 기존 — 변경 이력 기록 (`MassUploadIl2ExistingMeasureHistoryRecorder`)

```
record(before, after, requesterId)
  ├─ measureOwnerId 변경  → UPDATE_STAFFING (saveChangeRecord, log 미적재)
  └─ 4개 필드 변경        → UPDATE_INFO (updateMeasureInfoLogWithVersion, log + version max+1)
```

### 히스토리 기록 요약

| 시점 | 조건 | 기록 내용 |
|------|------|----------|
| `prepareTreeAndMeasures` | Initiative 변경 시 | `MOVE_NODE` (measure_log 미적재) |
| 시트 상태 반영 (기존/신규 공통) | 상태 변경 시 | `CHANGE_STATUS` + measure_log |
| 신규 Measure 생성 (IL1/IL2) | 항상 | `CREATE`, `LEVEL_CHANGED` |
| IL2 task plan 단계 | 시트에 task rows 있으면 항상 | task_history version N (전량 캡처) |
| IL2 task impl 단계 | 실제 변경 있을 때만 | task_history version N+1 (전량 캡처) |
| IL2 potential impl 단계 | 실제 변경 있을 때만 | potential_history version M |
| IL2 기존 recorder | measure_owner 변경 시 | `UPDATE_STAFFING` (measure_log 미적재) |
| IL2 기존 recorder | 4개 필드 중 1개라도 변경 시 | `UPDATE_INFO` + measure_log (version max+1) |

---

## 6. `NodeMeasureVersionZeroSaveService`와의 관계

```java
// 일반 Measure 생성 플로우 전용 (Mass Upload에서는 호출 안 함)
NodeMeasureVersionZeroSaveService.saveVersionZero(nodeMeasureId)
  └─ measureUnifiedLogUseCase.createMeasureInfoLog(nodeMeasureId)
      └─ MeasureInfoCreateHistoryConverter로 현재 상태 스냅샷 → version 0 기록
```

Mass Upload의 신규 Measure는 `NodeMeasureCommandUseCase`로 생성 후
`NodeMeasureVersionZeroSaveService`를 호출하지 않음 →
**version 0 스냅샷은 Mass Upload Apply에서 저장되지 않음**

---

## 7. 트랜잭션 구조

```
[Outer Transaction]
  MassUploadExecuteService.execute()
  ├─ Phase 1: Parse
  ├─ Phase 2: Map Build
  ├─ Phase 3: Validate
  └─ Phase 4: Apply (별도 트랜잭션)
      └─ [REQUIRES_NEW Transaction]
          MassUploadApplyExecutor.runInNewTransaction()
          └─ MassUploadApplyService.apply()
              ├─ buildApplyContext()
              ├─ prepareTreeAndMeasures()    ← MOVE_NODE 처리
              └─ applyMeasuresTasksAndPotentials()

Apply 실패 시 → Outer Transaction은 계속 진행 (응답/로그 저장 보장)
```

---

## 8. 주요 파일 경로

| 파일 | 역할 |
|------|------|
| `massupload/application/MassUploadApplyService.java` | Apply 전체 오케스트레이터, MOVE_NODE 처리 |
| `massupload/application/MassUploadApplyExecutor.java` | REQUIRES_NEW 트랜잭션 래퍼 |
| `massupload/application/apply/MassUploadMeasureGroupApplyCoordinator.java` | 기존/신규 + 레벨 라우터, before 스냅샷 전달 |
| `massupload/application/apply/MassUploadIl0MeasureGroupApplyProcessor.java` | IL0 처리 (Task/Potential 미지원) |
| `massupload/application/apply/MassUploadIl1MeasureGroupApplyProcessor.java` | IL1 처리 (plan 테이블만) |
| `massupload/application/apply/MassUploadIl2MeasureGroupApplyProcessor.java` | IL2 처리 |
| `massupload/application/apply/MassUploadIl2ExistingMeasureHistoryRecorder.java` | IL2 기존 변경 이력 (UPDATE_STAFFING / UPDATE_INFO) |
| `massupload/application/apply/MassUploadMeasureTaskSaveService.java` | Task plan/impl 저장, history 조건부 기록 |
| `massupload/application/apply/MassUploadPotentialExecutionPersistService.java` | Potential impl 저장, history 조건부 기록 |
| `massupload/application/apply/MassUploadMeasureSheetRowSyncService.java` | Sheet Sync 조율 |
| `massupload/application/apply/MassUploadApplyMeasureStatusApplier.java` | 상태 반영 + CHANGE_STATUS 이력 기록 |
| `measurelog/application/MeasureHistoryLogSaveService.java` | 히스토리 기록 facade |
| `measurelog/application/MeasureUnifiedLogOrchestrator.java` | history + log 동시 저장 핵심 |

---

## 9. `node_measure_history` × `measure_log` 적재 정책

### `node_measure_history` change_type_code별 measure_log 연결 여부

| change_type | 코드 | measure_log 적재 | log_type_code |
|---|---|:---:|---|
| CREATE | 01 | ✓ | `01` 메저 등록 |
| UPDATE_INFO | 02 | ✓ | `02` 메저 정보수정 / `07` 메저 정보 등록 |
| CHANGE_LEVEL_STATUS | 04 | ✓ | `06` 레벨 변경 |
| CHANGE_STATUS | 05 | ✓ | `05` 메저 상태변경 |
| UPDATE_STAFFING | 03 | ✗ | — |
| MOVE_NODE | 09 | ✗ | — (log type 자체 없음) |
| DELETE | 06 | ✗ | — |
| RESTORE | 08 | ✗ | — |

### Mass Upload IL2 기존 — 이력 기록 정책

| 상황 | node_measure_history | measure_log | version |
|------|:---:|:---:|:---:|
| Initiative 변경 (MOVE_NODE) — prepareTreeAndMeasures | ✓ | ✗ | `null` |
| 상태 변경 (CHANGE_STATUS) — sync 단계 | ✓ | ✓ | `null` |
| measure_owner 변경 (UPDATE_STAFFING) — recorder | ✓ | ✗ | `null` |
| 4개 필드 중 하나라도 변경 (UPDATE_INFO) — recorder | ✓ | ✓ | `max+1` |
| task plan 변경 — plan 단계 | — | ✓ (`measure_task_history`) | `N` |
| task impl 변경 있을 때 — impl 단계 | — | ✓ (`measure_task_history`) | `N+1` |
| potential 변경 있을 때 | — | ✓ (`measure_potential_history`) | `M` |
| 아무 변경 없음 | ✗ | ✗ | — |
