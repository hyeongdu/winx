# Measure History 캡처 규칙

## 개요

`node_measure` 수정 이벤트 발생 시, 해당 `node_measure_id`에 속한 **활성 상태(`is_active=true`)의 모든 task / potential row를 빠짐없이 히스토리로 저장**한다.

### 핵심 원칙

- **전량 캡처** — 변경 여부와 무관하게 해당 시점의 모든 활성 row를 insert한다. 아무 필드도 바뀌지 않은 row도 동일하게 저장된다.
- **is_changed는 기록 여부를 결정하지 않는다** — is_changed_*는 "어떤 필드가 바뀌었는지"를 표시하는 메타 정보일 뿐이다. false여도 row는 반드시 저장된다.
- **삭제된 row는 캡처하지 않는다** — `is_active=false`로 soft-delete된 task/potential은 해당 시점부터 캡처 대상에서 제외된다. 삭제 자체는 히스토리 row를 남기지 않는다.
- **version으로 시점 복원** — 같은 version을 가진 row 집합이 그 순간의 measure 전체 상태를 나타낸다. `version=N`인 row 전체를 조회하면 그 시점의 task/potential 전체 스냅샷을 얻을 수 있다.

### 예시

| 이벤트 | task A | task B | task C (삭제됨) |
|--------|--------|--------|----------------|
| version=1 저장 시 | row 저장 (is_changed=true) | row 저장 (is_changed=false) | 저장 안 함 |

→ `version=1`로 조회하면 그 시점의 task A, B 전체 상태를 복원할 수 있다.

---

## 캡처 대상 테이블

| 그룹 | 테이블 | 역할 |
|------|--------|------|
| Potential | `measure_potential_history` | potential 헤더 스냅샷 |
| Potential | `measure_potential_detail_history` | potential 월별 금액 스냅샷 |
| Task | `measure_task_history` | task 스냅샷 |

---

## 버전 관리 규칙

### version 정의

| version 값 | 의미 |
|-----------|------|
| `0` | 초기 스냅샷 — 최초 저장 시점의 상태. 변경 감지의 기준선으로 사용 |
| `1` 이상 | 변경 이력 — 수정 이벤트 발생 시마다 증가 |

### version 증가 단위

- `node_measure_id` 기준으로 potential, task 각각 독립적으로 `version`이 증가한다.
- 즉, potential 수정이 없더라도 동일 `node_measure` 수정 이벤트 시 함께 캡처되며 version이 증가한다.

---

## is_changed 플래그 규칙

### 공통 규칙

| 필드 | 설명 |
|------|------|
| `is_changed` | 해당 버전에서 하나라도 변경된 필드가 있으면 `1`, 없으면 `0` |
| `is_changed_*` | 컬럼별 변경 여부. 해당 컬럼이 이전 version 대비 변경된 경우 `1` |

- `version = 0` (초기 스냅샷)인 경우 `is_changed = 0`, 모든 `is_changed_* = 0`으로 저장한다.
- 이전 version과 값이 동일하면 `is_changed_* = 0`을 유지한다.

### measure_potential_history is_changed 컬럼 목록

| 컬럼 | 감지 대상 |
|------|----------|
| `is_changed` | 전체 변경 여부 |
| `is_changed_measure_account_code` | 계정 코드 변경 |
| `is_changed_measure_account_name` | 계정명 변경 |

### measure_potential_detail_history is_changed 컬럼 목록

| 컬럼 | 감지 대상 |
|------|----------|
| `is_changed_jan` ~ `is_changed_dec` | 월별 금액 변경 |
| `is_changed_total_amount` | 연간 합계 변경 |

### measure_task_history is_changed 컬럼 목록

| 컬럼 | 감지 대상 |
|------|----------|
| `is_changed` | 전체 변경 여부 |
| `is_changed_action` | Action 변경 |
| `is_changed_task_status_code` | 상태 코드 변경 |
| `is_changed_plan_start_date` | 계획 시작 일자 변경 |
| `is_changed_plan_end_date` | 계획 종료 일자 변경 |
| `is_changed_start_date` | 수행 시작 일자 변경 |
| `is_changed_end_date` | 수행 종료 일자 변경 |
| `is_changed_diff_end_day` | 계획-실행 날짜 차이 변경 |
| `is_changed_remarks` | Remarks 변경 |

---

## 테이블별 구조 특이사항

### measure_potential_history / measure_potential_detail_history

- **2단계 구조** — 헤더(`measure_potential_history`)와 디테일(`measure_potential_detail_history`)이 분리되어 있다.
- `measure_potential_detail_history.measure_potential_history_id`로 버전과 연결된다.
- 즉, 특정 버전의 헤더 + 해당 시점의 월별 금액 전체를 함께 복원할 수 있다.

```
measure_potential
  └── measure_potential_detail (연도별 월별 금액)

measure_potential_history          ← 헤더 스냅샷 (version 관리)
  └── measure_potential_detail_history  ← 디테일 스냅샷 (measure_potential_history_id로 연결)
```

### measure_task_history

- **Flat 단일 구조** — 자식 테이블 없이 한 행으로 완결된다.
- `tracking_id`를 스냅샷에 함께 저장하여, 캡처 시점의 plan 연결 정보를 보존한다.
- `diff_end_day`는 `end_date - plan_end_date` 계산값을 스냅샷 시점에 고정 저장한다.

```
measure_task

measure_task_history  ← 단일 행 스냅샷 (version 관리, tracking_id 포함)
```

---

## 캡처 흐름 요약

```
node_measure 수정 이벤트 발생
│
├── is_active=true인 measure_potential 전체 (node_measure_id 기준)
│     ├── measure_potential_history 저장 (version++) ← 변경 여부 무관, 전량 insert
│     │     └── is_changed_* 플래그 계산 후 저장 (변경 없으면 전부 false, 그래도 row는 저장)
│     └── measure_potential_detail_history 저장
│           └── measure_potential_history_id로 연결
│
└── is_active=true인 measure_task 전체 (node_measure_id 기준)
      └── measure_task_history 저장 (version++) ← 변경 여부 무관, 전량 insert
            └── is_changed_* 플래그 계산 후 저장 (변경 없으면 전부 false, 그래도 row는 저장)
```

---

## 관련 테이블 목록

| 테이블 | 유형 | 비고 |
|--------|------|------|
| `node_measure` | 원본 | 캡처 기준 키 |
| `measure_potential` | 원본 | potential 헤더 |
| `measure_potential_detail` | 원본 | potential 월별 금액 |
| `measure_potential_history` | 히스토리 | potential 헤더 스냅샷 |
| `measure_potential_detail_history` | 히스토리 | potential 디테일 스냅샷 |
| `measure_task` | 원본 | task 마스터 |
| `measure_task_history` | 히스토리 | task 스냅샷 |

---

## 구현 가이드 (policy package)

- 정책 인터페이스: `com.lge.winx.biz.measure.measurelog.policy.MeasureHistoryCapturePolicy`
- 공통 버전 Resolver: `com.lge.winx.biz.measure.measurelog.application.component.MeasureHistoryVersionResolver`
  - `nextPotentialVersion(nodeMeasureId)`: potential 전체 공통 version 채번
  - `nextTaskVersion(nodeMeasureId)`: task 전체 공통 version 채번
- 저장 흐름 권장:
  1. resolver로 version 1회 채번
  2. `is_active=true`인 node_measure_id 하위 potential/task **전량** 스냅샷 저장 (변경 여부 무관)
  3. `version=0`은 모든 `is_changed* = 0`
  4. `version>0`은 직전 version과 비교해 `is_changed*` 계산 (아무것도 안 바뀌었으면 전부 false — 그래도 row는 저장)
  5. `is_active=false` row는 캡처 대상에서 제외 (삭제 row는 히스토리 미생성)
  6. 마지막에 `measure_log`를 동일 version으로 저장
