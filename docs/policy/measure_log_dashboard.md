# Measure Log 규격 대시보드

> `measure_log` · `measure_log_type_code` · `measure_log_target_code`

---

## 메저 (Measure)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 01 | 메저 등록 | Measure Create | 그 외 | 등록 | 00 · Measure | node_measure_history | 필수 | 선택 | 메저 최초 생성 완료 시 | 연결됨 |
| 02 | 메저 정보수정 | Measure Update Info | identification | 수정 | 00 · Measure | node_measure_history | 필수 | 선택 | update(act/fc) 화면 information 필드 수정 저장 시 또는 mass upload il2 레벨에서 동일 필드 수정 시 → node_measure_history(v1+, version 관리) → measure_log에서 해당 history id 참조 | 연결됨 |
| 05 | 메저 상태변경 | Measure Change Status | 그 외 | 상태 변경 | 00 · Measure | node_measure_history | 필수 | 선택 | 메저 status 값 변경 시 | 연결됨 |
| 06 | 레벨 변경 | Level Changed | 그 외 | 레벨 변경 | 00 · Measure | node_measure_history | 필수 | 선택 | measure_level_code 변경 확정 시 | 미연결 |
| 07 | 메저 정보 등록 | Measure Info Create | identification | 등록 | 00 · Measure | node_measure_history | 필수 | 선택 | il1 → il2 전환 시 (node_measure_history v0 생성) | 미연결 |

---

## 태스크 (Task)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 11 | 태스크 등록 | Task Create | task | 등록 | 01 · Task | measure_task_history | 필수 | 선택 | il1 → il2 전환 시 (measure_task_history v0 생성) | 미연결 |
| 12 | 태스크 수정 | Task Update | task | 수정 | 01 · Task | measure_task_history | 필수 | 선택 | act/fc 대상 필드 변경 저장 시 → measure_task_history(v1+, version 관리) 생성 | 미연결 |

---

## Potential

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 21 | Potential 등록 | Potential Create | potential | 등록 | 02 · Potential | measure_potential_history | 필수 | 선택 | il1 → il2 전환 시 (measure_potential_history v0 생성) | 미연결 |
| 22 | Potential 수정 | Potential Update | potential | 수정 | 02 · Potential | measure_potential_history | 필수 | 선택 | act/fc 대상 필드 변경 저장 시 → measure_potential_history(v1+, version 관리) 생성 | 미연결 |

---

## 레벨상향 승인 (Level Up Approval)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 31 | 레벨상향 승인 요청 | Level Up Request | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 레벨상향 승인 요청 제출 시 | 미연결 |
| 32 | 레벨상향 승인 | Level Up Approved | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 승인자가 레벨상향 승인 처리 시 | 미연결 |
| 33 | 레벨상향 승인재검토 | Level Up Re-review | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 승인자가 재검토 반려 처리 시 | 미연결 |
| 34 | 레벨상향 승인 취소 | Level Up Approved Cancelled | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 승인자가 승인 취소 처리 시 | 미연결 |
| 35 | 레벨상향 승인 요청 취소 | Level Up Request Cancelled | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 요청자가 승인 요청 취소 시 | 미연결 |

---

## 제출 (Submission)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 41 | 제출완료 | Submission Completed | 그 외 | 제출 | 04 · Submission | measure_submission | 필수 | 미사용 | 메저 데이터 제출 완료 시 | 미연결 |

---

## 드랍 승인 (Drop Approval)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 51 | 드랍 승인 요청 | Drop Request | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 드랍 승인 요청 제출 시 | 미연결 |
| 52 | 드랍 승인 | Drop Approved | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 승인자가 드랍 승인 처리 시 | 미연결 |
| 53 | 드랍 승인재검토 | Drop Re-review | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 승인자가 재검토 반려 처리 시 | 미연결 |
| 54 | 드랍 승인 요청 취소 | Drop Request Cancelled | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 요청자가 드랍 요청 취소 시 | 미연결 |

---

## 권한이관 승인 (Transfer Approval)

| 코드 | 로그 유형 | 영문명 | 유형 1 | 유형 2 | target | ref 테이블 | actor_id | comment | 기록 시점 | 연결 상태 |
|------|-----------|--------|--------|--------|--------|------------|----------|---------|----------|----------|
| 61 | 권한이관 승인 요청 | Transfer Request | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 권한이관 승인 요청 제출 시 | 미연결 |
| 62 | 권한이관 승인 | Transfer Approved | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 승인자가 권한이관 승인 처리 시 | 미연결 |
| 63 | 권한이관 승인재검토 | Transfer Re-review | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 필수 | 승인자가 재검토 반려 처리 시 | 미연결 |
| 64 | 권한이관 승인 요청 취소 | Transfer Request Cancelled | 그 외 | 승인 | 03 · Approval | measure_approval_history | 필수 | 선택 | 요청자가 권한이관 요청 취소 시 | 미연결 |
