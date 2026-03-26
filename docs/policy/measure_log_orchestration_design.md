# Measure Log 오케스트레이션 설계

## 목적

`MeasureService`, `TaskService`, `PotentialService`, `ApprovalService`, `SubmissionService` 등 여러 도메인 서비스에서
로그를 남길 때, 각 서비스가 history/measure_log 내부 구현을 알지 않아도 되도록 공통 오케스트레이션 구조를 정의한다.

---

## 설계 원칙 반영

1. **서비스 분리**
   - 각 도메인 서비스는 직접 `history`/`measure_log`를 저장하지 않는다.
   - 중앙 진입점 `MeasureUnifiedLogUseCase`(application)만 호출한다.

2. **트랜잭션 일관성**
   - history + `measure_log` 저장은 `@Transactional`로 단일 트랜잭션에서 처리한다.
   - 실패 시 둘 다 롤백한다.

3. **Converter 분리**
   - 로그 유형별 converter를 분리한다.
   - 예: `MeasureCreateLogConverter`, `TaskUpdateLogConverter`, `LevelUpRequestLogConverter`.

4. **호출 파라미터 최소화**
   - 호출 서비스는 `nodeMeasureId`, `actorId`, `event payload`만 전달한다.
   - 레벨코드, version, target/type 코드, ref id는 내부에서 결정한다.

5. **명확한 UseCase 이름**
   - `measure_log_type_code` 기준으로 메서드 분리.
   - 예: `createMeasureLog()`, `updateMeasureInfoLog()`, `changeMeasureStatusLog()`, `levelChangedLog()`, `createMeasureInfoLog()`.

6. **버전 정책별 UseCase 분리**
   - 같은 유형이라도 version 정책을 명시적으로 분리한다.
   - 예:
     - `updateMeasureInfoLogWithVersion()`
     - `updateMeasureInfoLogWithoutVersion()`

7. **코드성 값 Enum 통합 관리**
   - 문자열 하드코딩 금지.
   - `measure_log_type_code`, `measure_log_target_code`, 버전관리여부, 유형1/유형2를 한 enum에서 관리.
   - 권장 enum: `UnifiedMeasureLogType`.

8. **통합 저장 + 단독 저장 분리**
   - `saveHistoryAndLog(...)`
   - `saveHistoryOnly(...)`
   - 호출 서비스가 명시적으로 선택한다.

---

## 권장 패키지 구조

```text
com.lge.winx.biz.measure.measurelog
  ├─ application
  │   ├─ MeasureUnifiedLogUseCase.java
  │   ├─ MeasureUnifiedLogOrchestrator.java
  │   ├─ converter
  │   │   ├─ MeasureLogHistoryConverter.java
  │   │   ├─ measure/*.java
  │   │   ├─ task/*.java
  │   │   ├─ potential/*.java
  │   │   └─ approval/*.java
  │   └─ command
  │       ├─ CreateMeasureLogCommand.java
  │       ├─ UpdateMeasureInfoLogCommand.java
  │       └─ ...
  ├─ domain
  │   └─ UnifiedMeasureLogType.java
  └─ persistence
      ├─ HistoryWriter.java
      └─ MeasureLogWriter.java
```

---

## Unified Enum 제안

`UnifiedMeasureLogType` 필드:

- `code` (`measure_log_type_code`)
- `targetCode` (`measure_log_target_code`)
- `type1` (identification/task/potential/approval/submission/기타)
- `type2` (등록/수정/상태변경/레벨변경/승인/제출)
- `versionPolicy` (`NONE`, `V0_ONLY`, `VERSIONED`, `CONDITIONAL`)
- `historyTable`

대표 매핑:

- `01` MEASURE_CREATE / target `00` / `NONE`
- `02` MEASURE_UPDATE_INFO / target `00` / `CONDITIONAL`
- `05` MEASURE_CHANGE_STATUS / target `00` / `NONE`
- `06` LEVEL_CHANGED / target `00` / `NONE`
- `07` MEASURE_INFO_CREATE / target `00` / `V0_ONLY`
- `11` TASK_CREATE / target `01` / `V0_ONLY`
- `12` TASK_UPDATE / target `01` / `VERSIONED`
- `21` POTENTIAL_CREATE / target `02` / `V0_ONLY`
- `22` POTENTIAL_UPDATE / target `02` / `VERSIONED`
- `31~35`, `51~54`, `61~64`, `41` / `NONE`

---

## 통합 오케스트레이션 흐름

1. UseCase 메서드 호출 (`updateMeasureInfoLogWithVersion(...)`)
2. `UnifiedMeasureLogType` 선택
3. converter가 history entity/command 생성
4. version resolver가 version 계산 (필요 유형만)
5. history 저장
6. 선택한 모드에 따라:
   - `saveHistoryAndLog`: `measure_log` 저장
   - `saveHistoryOnly`: history만 저장

---

## 현재 코드 기준 영향 서비스 (호출/연결 대상)

### Measure 계열

- `NodeMeasureCommandService`
- `MeasureHistoryLogSaveService`
- `MeasureIL1TemporarySaveHistoryLogService`
- `MeasureListCompleteSingleService`
- `MeasureListDropSingleService`
- `NodeMeasureIl2SaveService`
- `NodeMeasureVersionZeroSaveService`
- `MeasureStatusChangeChangeHistoryService`
- `MeasureOwnerChangeHistoryService`
- `MeasureMoveHistorySaveService`
- `MeasureLevelChangeHistoryService`

### Task 계열

- `TaskHistoryLogSaveService`
- `TaskExecutionSaveService`
- `TaskPlanDateUpdateService`
- `MassUploadMeasureTaskSaveService`
- `TaskImplementationDataFromPlanService`

### Potential 계열

- `PotentialHistoryLogSaveService`
- `PotentialHistoryRecorder`
- `PotentialCurrencyChangeService`
- `PotentialImplementationDataFromPlanService`

### Approval 계열

- `ApprovalHistoryLogRecorder`
- `LevelUpApprovalRequestCommandService`
- `MeasureApprovalLevelUpApproveCommandService`
- `MeasureApprovalLevelUpRejectCommandService`
- `MeasureApprovalLevelUpApproveCancelCommandService`
- `MeasureApprovalLevelUpRequestCancelCommandService`
- `MeasureDropApprovalRequestCommandService`
- `MeasureApprovalDropApproveCommandService`
- `MeasureApprovalDropRejectCommandService`
- `MeasureApprovalDropRequestCancelCommandService`
- `MeasureOwnerTransferApprovalRequestCommandService`
- `MeasureApprovalOwnerTransferApproveCommandService`
- `MeasureApprovalOwnerTransferRejectCommandService`
- `MeasureApprovalOwnerTransferRequestCancelCommandService`

### Submission / MassUpload

- `MeasureSubmissionService`
- `MassUploadIl2MeasureGroupApplyProcessor`

---

## 진행 계획

### 1단계: 공통 계약/Enum 정리

- `UnifiedMeasureLogType` 추가
- `MeasureUnifiedLogUseCase` 인터페이스 추가
- 기존 `ComMeasureLogTypeCode`/`MeasureLogTypeCode`와 브릿지 제공

### 2단계: 오케스트레이터 + Converter 골격

- `MeasureUnifiedLogOrchestrator` 구현
- Measure/Task/Potential/Approval converter 기본 구현
- `saveHistoryAndLog`, `saveHistoryOnly` 모두 제공

### 3단계: 도메인별 순차 전환

- Measure 계열 → Task 계열 → Potential 계열 → Approval 계열 순으로 마이그레이션
- 기존 직접 저장 호출 제거

### 4단계: 검증/정리

- 회귀 테스트: 로그 누락/중복/버전 계산 확인
- 정책 문서(`measure_log_policy.md`, `measure_log_dashboard.md`)와 코드 동기화

---

## API Impact Matrix

로그 오케스트레이션 구조 변경 시 영향받는 API를 `직접 영향(로그 생성)`과 `간접 영향(로그 조회)`으로 구분한다.

### 직접 영향 API (로그 생성 트리거)

#### Node Measure Command

- `POST /v2/measure/node-measures`
- `POST /v2/measure/node-measures/temporary/il0`
- `POST /v2/measure/node-measures/temporary/il1`
- `POST /v2/measure/node-measures/save/il2`
- `POST /v2/measure/node-measures/save/execution/tasks`
- `POST /v2/measure/node-measures/save/execution/potentials`
- `POST /v2/measure/node-measures/save/drop`
- `POST /v2/measure/node-measures/save/complete`

#### Approval Command

- `POST /v2/measures/approvals/requests/drop`
- `POST /v2/measures/approvals/requests/level-up`
- `POST /v2/measures/approvals/requests/measure-owner-transfer`
- `POST /v2/measures/approvals/approver/drop/approve`
- `POST /v2/measures/approvals/approver/drop/reject`
- `POST /v2/measures/approvals/approver/owner-transfer/approve`
- `POST /v2/measures/approvals/approver/owner-transfer/reject`
- `POST /v2/measures/approvals/approver/level-up/approve`
- `POST /v2/measures/approvals/approver/level-up/reject`
- `POST /v2/measures/approvals/approver/level-up/approval-cancel`
- `POST /v2/measures/approvals/request-cancel/drop`
- `POST /v2/measures/approvals/request-cancel/owner-transfer`
- `POST /v2/measures/approvals/request-cancel/level-up`

#### Submission / Mass Upload

- `POST /v2/measure-submissions/{measureId}/submit`
- `POST /v2/measure/mass-upload`

### 간접 영향 API (로그 조회/라벨)

- `GET /v2/measure/node-measures/{id}/history`
- `GET /v2/measure/node-measures/{id}/specification/measure-history`
- `GET /v2/measure/node-measures/{id}/execution/tasks/history`
- `GET /v2/measure/node-measures/{id}/execution/potentials/history`
- `GET /v2/measure/node-measures/{id}/execution/potentials/history/{historyId}`

### 영향 포인트

- `measure_log_type_code` enum 변경 시:
  - 저장 로직의 코드 매핑 값
  - 조회 응답의 코드→이름 변환(`fromCode`)
  - 대시보드/필터의 유형1·유형2 매핑
- 오케스트레이터 도입 시:
  - 기존 서비스의 직접 history/log 저장 호출 제거
  - 통합 UseCase 호출로 교체

---

## API별 로그 코드 매핑 (초안)

아래 표는 오케스트레이션 전환 시 기준 매핑이다. 실제 적용 시 도메인 규칙(승인 상태, 변경 필드 유무)에 따라 일부 조건 분기된다.

| API | 주요 로그 코드 |
|-----|----------------|
| `POST /v2/measure/node-measures` | `01` (Measure Create) |
| `POST /v2/measure/node-measures/temporary/il0` | history only 또는 로그 미생성(정책 선택) |
| `POST /v2/measure/node-measures/temporary/il1` | `02` (Measure Update Info, 조건부 version) |
| `POST /v2/measure/node-measures/save/il2` | `02` (Measure Update Info) |
| `POST /v2/measure/node-measures/save/execution/tasks` | `11`/`12` (Task Create/Update) |
| `POST /v2/measure/node-measures/save/execution/potentials` | `21`/`22` (Potential Create/Update) |
| `POST /v2/measure/node-measures/save/drop` | `05` (Measure Change Status) |
| `POST /v2/measure/node-measures/save/complete` | `05` (Measure Change Status) |
| `POST /v2/measures/approvals/requests/level-up` | `31` (Level Up Request) |
| `POST /v2/measures/approvals/requests/drop` | `51` (Drop Request) |
| `POST /v2/measures/approvals/requests/measure-owner-transfer` | `61` (Transfer Request) |
| `POST /v2/measures/approvals/approver/level-up/approve` | `32` (Level Up Approved) |
| `POST /v2/measures/approvals/approver/level-up/reject` | `33` (Level Up Re-review) |
| `POST /v2/measures/approvals/approver/level-up/approval-cancel` | `34` (Level Up Approved Cancelled) |
| `POST /v2/measures/approvals/request-cancel/level-up` | `35` (Level Up Request Cancelled) |
| `POST /v2/measures/approvals/approver/drop/approve` | `52` (Drop Approved) |
| `POST /v2/measures/approvals/approver/drop/reject` | `53` (Drop Re-review) |
| `POST /v2/measures/approvals/request-cancel/drop` | `54` (Drop Request Cancelled) |
| `POST /v2/measures/approvals/approver/owner-transfer/approve` | `62` (Transfer Approved) |
| `POST /v2/measures/approvals/approver/owner-transfer/reject` | `63` (Transfer Re-review) |
| `POST /v2/measures/approvals/request-cancel/owner-transfer` | `64` (Transfer Request Cancelled) |
| `POST /v2/measure-submissions/{measureId}/submit` | `41` (Submission Completed) |
| `POST /v2/measure/mass-upload` | `07`, `11`, `12`, `21`, `22`, `02` (배치 처리 내 행위별 발생) |

---

## API별 완성형 매트릭스

아래 표는 API 단위로 history 저장 대상, version 정책, `saveHistoryOnly(...)` 선택 가능 여부를 함께 명시한다.

| API | 로그 코드 | 필수 history/ref 테이블 | version 정책 | `saveHistoryOnly` 가능 |
|-----|----------|-------------------------|-------------|------------------------|
| `POST /v2/measure/node-measures` | `01` | `node_measure_history` | none | Y |
| `POST /v2/measure/node-measures/temporary/il0` | (정책형) | `node_measure_history` 또는 없음 | none | Y |
| `POST /v2/measure/node-measures/temporary/il1` | `02` | `node_measure_history` | conditional (`IL2+` + trigger 필드 변경 시 `v1+`, 아니면 `NULL`) | Y |
| `POST /v2/measure/node-measures/save/il2` | `02` | `node_measure_history` | conditional (`IL2+` + trigger 필드 변경 시 `v1+`, 아니면 `NULL`) | Y |
| `POST /v2/measure/node-measures/save/execution/tasks` | `11`/`12` | `measure_task_history` | `11=v0`, `12=v1+` | Y |
| `POST /v2/measure/node-measures/save/execution/potentials` | `21`/`22` | `measure_potential_history` + `measure_potential_detail_history` | `21=v0`, `22=v1+` | Y |
| `POST /v2/measure/node-measures/save/drop` | `05` | `node_measure_history` | none (`NULL`) | Y |
| `POST /v2/measure/node-measures/save/complete` | `05` | `node_measure_history` | none (`NULL`) | Y |
| `POST /v2/measures/approvals/requests/level-up` | `31` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/requests/drop` | `51` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/requests/measure-owner-transfer` | `61` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/level-up/approve` | `32` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/level-up/reject` | `33` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/level-up/approval-cancel` | `34` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/request-cancel/level-up` | `35` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/drop/approve` | `52` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/drop/reject` | `53` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/request-cancel/drop` | `54` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/owner-transfer/approve` | `62` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/approver/owner-transfer/reject` | `63` | `measure_approval_history` | none | Y |
| `POST /v2/measures/approvals/request-cancel/owner-transfer` | `64` | `measure_approval_history` | none | Y |
| `POST /v2/measure-submissions/{measureId}/submit` | `41` | `measure_submission` (ref) | none | N (업무상 로그 동반 권장) |
| `POST /v2/measure/mass-upload` | `07`, `11`, `12`, `21`, `22`, `02` | `node_measure_history`, `measure_task_history`, `measure_potential_history`, `measure_potential_detail_history` | 코드별 상이 (`07=v0`, `11=v0`, `12=v1+`, `21=v0`, `22=v1+`, `02=conditional`) | Y |

### 매트릭스 해석 기준

- `none`: version 컬럼을 관리하지 않음(일반적으로 `NULL`).
- `conditional`: `node_measure_history` 정책에 따름 (`IL2+` + trigger 필드 변경 시에만 버전 증가).
- `saveHistoryOnly`:
  - `Y`: 오케스트레이터가 `saveHistoryOnly(...)`를 노출해야 하는 유형
  - `N`: 업무적으로 history 단독 저장이 의미 없거나 항상 통합 저장이 필요한 유형

