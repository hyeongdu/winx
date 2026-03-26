# measure_approval_history 규칙

## 개요

`measure_approval_history`는 승인 관련 이벤트를 **로그 형태**로 기록하는 테이블이다.
`node_measure_history`처럼 스냅샷 기반 버전 관리가 아닌, 승인 흐름에서 발생하는 **모든 이벤트를 순서대로 append**하는 방식으로 동작한다.

- `version` 개념 없음 — `reg_dtm` 순서로 이벤트 흐름을 추적한다.
- `measure_approval_id`, `measure_approver_id`는 원본 테이블이 계속 업데이트되므로, **발생 당시 식별용**으로만 사용한다. 실제 상태 추적은 `approval_log_type_code`로 한다.
- `measure_level_code`는 이벤트 발생 당시의 레벨을 스냅샷으로 저장한다.

---

## 코드 정의

### approval_type_code — 승인 유형

어떤 목적으로 승인이 요청되었는지를 나타낸다.

| code | name | 설명 |
|------|------|------|
| `00` | 레벨 상향 | Measure Level 상향 승인 요청 |
| `01` | DROP | Measure Drop 요청 |
| `02` | 권한 이관 | Measure Owner 권한 이관 요청 |

### approval_log_type_code — 승인 로그 유형

승인 흐름에서 발생한 이벤트의 종류를 나타낸다.

| code | name | 설명 |
|------|------|------|
| `00` | 요청 | 승인 요청 로그 |
| `01` | 승인 | 승인 로그 |
| `02` | 요청 취소 | 승인 요청 취소 로그 |
| `03` | 재검토 | 재검토 로그 |
| `04` | 승인 취소 | 승인 취소 로그 |

---

## 이벤트 흐름 예시

### 레벨 상향 (approval_type_code = `00`)

```
00 요청       →  01 승인
             →  02 요청 취소
             →  03 재검토  →  01 승인
                            →  04 승인 취소
```

### DROP (approval_type_code = `01`) / 권한 이관 (approval_type_code = `02`)

동일한 `approval_log_type_code` 흐름을 따른다.

---

## 필드 설명

| 컬럼 | 설명 |
|------|------|
| `node_measure_id` | 대상 Measure ID |
| `measure_level_code` | 이벤트 발생 당시 레벨 (스냅샷) |
| `measure_approval_id` | 발생 당시 approval 식별용 (원본 계속 업데이트됨) |
| `measure_approver_id` | 발생 당시 approver 식별용 (원본 계속 업데이트됨) |
| `approval_type_code` | 승인 유형 (`00` 레벨 상향 / `01` DROP / `02` 권한 이관) |
| `approval_log_type_code` | 이벤트 종류 (`00` 요청 ~ `04` 승인 취소) |
| `comment` | 승인/거절/재검토 시 작성된 코멘트 |
| `reg_id` | 이벤트 발생 주체 ID |
| `reg_dtm` | 이벤트 발생 일시 |

---

## 관련 테이블

| 테이블 | 유형 | 비고 |
|--------|------|------|
| `node_measure` | 원본 | 대상 Measure |
| `measure_approval_history` | 이벤트 로그 | 버전 없음, 시계열 append |
| `com_code` | 코드 | `approval_type_code`, `approval_log_type_code` 참조 |
