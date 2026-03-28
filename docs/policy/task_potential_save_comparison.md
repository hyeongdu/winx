# Task / Potential 저장 경로 비교: 웹 서비스 vs Mass Upload

> 웹 서비스(임시저장·실행 저장)와 Mass Upload에서 Task·Potential이 어떤 경로로,
> 어떤 테이블에, 어떤 패턴으로 저장되는지 비교한다.

---

## 1. 개요 — 진입점별 역할 분리

| 진입점 | 서비스 | 대상 |
|--------|--------|------|
| 웹 임시저장 (IL2 레벨) | `NodeMeasureTemporarySaveIL1Service` | plan 테이블 저장 + impl 연동 |
| 웹 Task 실행 저장 | `TaskExecutionSaveService` | measure_task (impl 컬럼) 직접 저장 |
| 웹 Potential 실행 저장 | `PotentialExecutionSaveService` | measure_potential / detail 직접 저장 |
| Mass Upload IL2 Plan | `MassUploadMeasureTaskSaveService.savePlanColumnsTasks` | measure_task (plan 컬럼) 직접 저장 |
| Mass Upload IL2 Impl | `MassUploadMeasureTaskSaveService.saveImplementationColumnsTasks` | measure_task (impl 컬럼) 직접 저장 |
| Mass Upload Potential Plan | `MassUploadPotentialPlanApplyService` | measure_potential_plan 저장 (history 없음) |
| Mass Upload Potential Impl | `MassUploadPotentialImplementationApplyService` | measure_potential / detail 저장 + history |

---

## 2. Task 저장 경로 상세

### 2-1. 웹 임시저장 IL2 (`NodeMeasureTemporarySaveIL1Service`)

```
요청 (TaskPlanItemRequest)
  │
  ├─ applyCommonTemporarySave()
  │     → measure_task_plan  INSERT / UPDATE   (plan 테이블만 먼저 저장)
  │
  └─ updateTaskPlanDatesForIL2()
        │
        ├─ 변경 감지: 저장 전 기존 plan vs 요청 비교
        │     수정 건: action / startDate / endDate 중 하나라도 다르면 포함
        │     신규 건: prev=null, trackingId로 신규 plan id 매칭
        │
        └─ taskPlanDateUpdateUseCase.updateTaskPlanDate()
              → measure_task (plan 컬럼) 업데이트
              → measure_task_history 기록 ★
```

**핵심**: plan 테이블 저장 후, **변경 감지된 건만** UseCase를 통해 measure_task에 연동.
변경이 없으면 measure_task는 건드리지 않는다. → history도 없다.

---

### 2-2. 웹 Task 실행 저장 (`TaskExecutionSaveService`)

```
요청 (SaveTaskExecutionRequest)
  │
  ├─ [before 스냅샷] findActiveByNodeMeasureId() → oldByTrackingId
  │
  ├─ 요청 items 루프:
  │     id 있음 → 기존 task UPDATE   (startDate / endDate / diffEndDay)
  │     id 없음 → 신규 task INSERT
  │
  ├─ 요청에 없는 기존 task → isActive=false (soft-delete)  ← full-replace 패턴
  │
  ├─ [after 스냅샷] findActiveByNodeMeasureId() → newByTrackingId
  │
  └─ taskHistoryRecorder.recordHistory(old, new)  → measure_task_history 전량 캡처 ★
```

**핵심**: 요청에 포함되지 않은 기존 task는 soft-delete.
항상 `measure_task_plan`을 거치지 않고 `measure_task`에 직접 저장.

---

### 2-3. Mass Upload — Plan 단계 (`savePlanColumnsTasks`)

```
시트 Task rows (MassUploadTaskSheetParsedRow)
  │
  ├─ [before 스냅샷] findActiveByNodeMeasureId() → oldByTrackingId
  │
  ├─ rows 루프:
  │     trackingId로 기존 measure_task 찾거나 신규 shell 생성
  │     plan_start_date / plan_end_date 저장
  │     (신규면) start_date=null, end_date=null, diff_end_day=null
  │     measure_task INSERT / UPDATE
  │     measure_task_plan INSERT / UPDATE  (동기화)
  │
  ├─ [after 스냅샷] findActiveByNodeMeasureId() → newByTrackingId
  │
  └─ taskHistoryRecorder.recordHistory(old, new)  → measure_task_history 전량 캡처 ★
       시트에 없는 기존 task → is_changed=false로 전량 포함
```

**핵심**: plan 테이블을 거치지 않고 `measure_task`에 직접 저장.
시트에 없는 기존 task는 soft-delete 안 함 — partial update 패턴.

---

### 2-4. Mass Upload — Impl 단계 (`saveImplementationColumnsTasks`)

```
시트 Task rows (IL2 파싱: plan + impl 컬럼 포함)
  │
  ├─ [before 스냅샷]
  │
  ├─ rows 루프:
  │     기존 task plan 컬럼 → 이미 있으면 덮어쓰지 않음 (plan 단계 보존)
  │     start_date / end_date 저장
  │     diff_end_day = Act/FC 종료 − Plan 종료
  │     measure_task INSERT / UPDATE
  │     measure_task_plan INSERT / UPDATE  (동기화)
  │
  ├─ [after 스냅샷]
  │
  └─ taskHistoryRecorder.recordHistory(old, new)  → measure_task_history 전량 캡처 ★
```

---

## 3. Potential 저장 경로 상세

### 3-1. 웹 임시저장 IL2 (`NodeMeasureTemporarySaveIL1Service`)

```
요청 (PotentialPlanItemRequest)
  │
  ├─ applyCommonTemporarySave()
  │     → measure_potential_plan  INSERT / UPDATE   (plan 테이블만 먼저 저장)
  │
  └─ updatePotentialPlansForIL2()
        │
        ├─ 변경 감지: 저장 전 기존 plan vs 요청 비교
        │     수정 건: accountCode / accountName 중 하나라도 다르면 포함
        │     신규 건: prev=null, accountCode+accountName으로 신규 plan id 매칭
        │
        └─ potentialPlanUpdateUseCase.updatePotentialPlan()
              → measure_potential / measure_potential_detail 업데이트
              → measure_potential_history 기록 ★
```

**핵심**: plan 테이블 저장 후, **accountCode/accountName 변경 감지된 건만** UseCase를 통해 measure_potential에 연동.

---

### 3-2. 웹 Potential 실행 저장 (`PotentialExecutionSaveService`)

```
요청 (SavePotentialExecutionRequest)
  │
  ├─ [before 스냅샷] findActiveByNodeMeasureId() → oldPotentialById + oldDetailsByPotentialId
  │
  ├─ 요청 items 루프:
  │     id 없음 → measure_potential + measure_potential_detail 신규 INSERT
  │     id 있음 → detailId로 measure_potential_detail UPDATE (금액 12개월 + total)
  │
  ├─ 요청에 없는 기존 potential → isActive=false (soft-delete)  ← full-replace 패턴
  │
  ├─ [after 스냅샷]
  │
  └─ potentialHistoryRecorder.recordHistory(old, new)  → measure_potential_history ★
       신규 potential → accountCode/Name is_changed=true, 금액 null→값 is_changed=true
       기존 potential → 변경된 금액만 is_changed=true
```

---

### 3-3. Mass Upload — Plan Potential (`MassUploadPotentialPlanApplyService`)

```
시트 Potential rows
  └─ measure_potential_plan INSERT / UPDATE
     history 없음  ← plan 테이블은 history 미기록
```

---

### 3-4. Mass Upload — Impl Potential (`MassUploadPotentialImplementationApplyService`)

```
시트 Potential rows
  │
  ├─ [before 스냅샷] findActiveByNodeMeasureId()
  │
  ├─ accountCode+accountName으로 기존 measure_potential 찾거나 신규 생성
  │     measure_potential INSERT / UPDATE
  │     measure_potential_detail INSERT / UPDATE
  │
  ├─ 시트에 없는 기존 potential → 건드리지 않음  ← partial update 패턴
  │
  ├─ [after 스냅샷]
  │
  └─ potentialHistoryRecorder.recordHistory(old, new)  → measure_potential_history ★
```

---

## 4. 핵심 차이 요약

### Task

| 항목 | 웹 임시저장 (IL2) | 웹 실행 저장 | Mass Upload |
|------|-----------------|-------------|-------------|
| 저장 경로 | plan 테이블 → UseCase → measure_task (간접) | measure_task 직접 | measure_task 직접 |
| plan 컬럼 저장 | plan 테이블에 저장 후 연동 | 건드리지 않음 | savePlanColumnsTasks에서 직접 |
| impl 컬럼 저장 | UseCase 통해 간접 | 직접 | saveImplementationColumnsTasks에서 직접 |
| 미포함 항목 처리 | UseCase 범위 내 처리 | **soft-delete** (full-replace) | **유지** (partial update) |
| 식별자 | DB id (task_plan_id) | DB id (task.id) | trackingId |
| history 기록 조건 | UseCase 내 변경 감지 시 | 항상 (before/after 전량) | 항상 (before/after 전량) |

### Potential

| 항목 | 웹 임시저장 (IL2) | 웹 실행 저장 | Mass Upload |
|------|-----------------|-------------|-------------|
| 저장 경로 | plan 테이블 → UseCase → measure_potential (간접) | measure_potential 직접 | measure_potential 직접 |
| plan 테이블 history | 없음 | - | 없음 |
| 미포함 항목 처리 | UseCase 범위 내 처리 | **soft-delete** (full-replace) | **유지** (partial update) |
| 신규 항목 식별 | accountCode+accountName으로 신규 plan 매칭 | id=null | accountCode+accountName |
| history 기록 조건 | UseCase 내 감지 시 | 항상 (before/after) | 항상 (before/after) |

---

## 5. 설계 의도 차이

### 웹 임시저장 — 2단계 간접 저장
- 목적: plan 단계에서는 plan 테이블만 관리, 실제 impl 연동은 UseCase 위임
- plan 테이블 변경 → 변경 감지 → UseCase 호출 → measure_task/potential 업데이트
- **변경 없으면 measure_task/potential은 건드리지 않음** → history도 없음

### 웹 실행 저장 — full-replace
- 목적: 화면에서 전체 목록을 다시 보내므로 요청에 없는 항목은 삭제
- `id=null` → 신규, `id 있음` → 수정, **요청에 없음** → soft-delete

### Mass Upload — partial update
- 목적: 시트에 일부 항목만 올라올 수 있음 → 없는 항목은 건드리지 않음
- **시트에 있는 행만 upsert**, 없는 행은 현재 상태 유지
- plan 컬럼과 impl 컬럼을 2단계로 나눠 각각 history 기록
