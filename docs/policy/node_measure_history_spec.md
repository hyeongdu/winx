# node_measure_history 캡처 규칙

## 개요

`node_measure` 수정 이벤트 발생 시 항상 히스토리를 캡처하지만, **수정된 필드의 종류에 따라 `version` 부여 여부가 달라진다.**

- **버전 관리 대상 필드** (`description`, `measure_frequency_code`, `measure_customized_code`, `assumption_of_measure`) 수정 시 → `version` 증가 (il2 이상 조건)
- **버전 관리 비대상 필드** 수정 시 → `version = NULL` 로 저장

---

## version 관리 규칙

### version 정의

| version 값 | 의미 |
|-----------|------|
| `0` | 초기 스냅샷 — 최초 저장 시점의 상태 |
| `1` 이상 | 버전 관리 대상 필드가 수정된 이력 |
| `NULL` | 버전 관리 비대상 필드만 수정된 이력 |

### version 증가 조건

`version`은 **il2 이상에서 아래 버전 관리 대상 필드가 수정된 경우에만** 증가한다.
그 외 수정은 히스토리 행을 남기되 `version = NULL`로 저장한다.

**버전 관리 대상 필드 (version++ 트리거)**

| 컬럼 | 설명 |
|------|------|
| `description` | 메저 설명 |
| `measure_frequency_code` | 개선효과유형 |
| `measure_customized_code` | 특화구분 |
| `assumption_of_measure` | 측정방법 |

```
수정 이벤트 발생
│
├── 위 4개 필드 중 하나라도 수정 (il2 이상)
│     └── version++ 하여 저장
│
└── 그 외 필드만 수정
      └── version = NULL 로 저장
```

---

## measure_change_type_code

`measure_change_type_code`는 이 캡처가 어떤 유형의 변경으로 발생했는지를 나타낸다.
(`com_code.group_code = 'measure_change_type'` 참조)

해당 코드를 통해 `version = NULL` 행과 `version` 부여 행을 유형별로 구분하여 조회할 수 있다.

---

## is_changed 플래그 규칙

`version`이 `NULL`이든 숫자이든 관계없이, **캡처 시점에 변경된 컬럼은 항상 `is_changed_* = 1`로 기록**한다.

| 필드 | 설명 |
|------|------|
| `is_changed_*` | 해당 컬럼이 이전 캡처 대비 변경된 경우 `1`, 동일하면 `0` |

### is_changed 컬럼 목록

| 컬럼 | 감지 대상 | version 트리거 |
|------|----------|---------------|
| `is_changed_description` | 메저 설명 변경 | O |
| `is_changed_measure_frequency_code` | Measure Frequency 변경 | O |
| `is_changed_measure_customized_code` | Measure Customized 변경 | O |
| `is_changed_assumption_of_measure` | 측정방법 변경 | O |
| `is_changed_measure_level_code` | Level 단계 변경 | - |
| `is_changed_measure_owner_id` | Measure Owner 변경 | - |
| `is_changed_pmo_id` | PMO 승인자 변경 | - |
| `is_changed_module_controller_id` | Module Controller 변경 | - |
| `is_changed_module_leader_id` | Module Leader 변경 | - |
| `is_changed_board_coach_id` | Board Coach 변경 | - |
| `is_changed_is_active` | 사용 여부 변경 | - |
| `is_changed_measure_status_code` | Measure 상태 변경 | - |
| `is_changed_measure_type_code` | Measure Type 변경 | - |
| `is_changed_node_module_id` | Module 변경 | - |
| `is_changed_node_initiative_id` | Initiative 변경 | - |

---

## 관련 테이블

| 테이블 | 유형 | 비고 |
|--------|------|------|
| `node_measure` | 원본 | 캡처 기준 |
| `node_measure_history` | 히스토리 | version 조건부 관리 |
| `com_code` | 코드 | `measure_change_type`, `measure_status_code` 등 참조 |

---

## 구현 가이드 (policy package)

- 공통 Resolver: `com.lge.winx.biz.measure.measurelog.application.component.NodeMeasureHistoryVersionResolver`
  - 규칙:
    - `measure_level_code >= IL2(02)` 이고,
    - `description`, `measure_frequency_code`, `measure_customized_code`, `assumption_of_measure` 중 하나라도 변경 시에만 `version = max + 1`
    - 위 조건 미충족 시 `version = NULL`
- 저장 순서 권장:
  1. `NodeMeasureHistoryChangeCommand` 생성 (`is_changed_*` 계산 완료 상태)
  2. Resolver로 version 결정
  3. `node_measure_history` 저장
  4. 동일 version(또는 null)로 `measure_log` 저장
