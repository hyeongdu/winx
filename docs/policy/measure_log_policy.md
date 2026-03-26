# measure_log 정책 문서

> 최초 작성일: 2026-03-26
> 대상 테이블: `measure_log`

---

## 1. 개요 및 목적

`measure_log`는 메저(Measure)와 관련된 모든 행위를 기록하는 통합 로그 테이블이다.

메저의 생애주기 전반(등록, 정보 수정, 상태 변경, 레벨 변경, 승인 프로세스, 제출 등)에서 발생하는 이벤트를 단일 테이블에 기록하며, 상세 데이터는 각 행위 유형에 대응하는 ref 테이블(history 테이블)에서 조회한다.

**주요 목적**

- 메저 관련 모든 행위의 이력 추적
- 행위 주체(actor) 및 시점 기록
- ref 테이블과의 연결을 통한 상세 데이터 조회 지원
- 승인 흐름(레벨상향 / 드랍 / 권한이관)의 상태 변화 추적

---

## 2. 테이블 스키마

```sql
CREATE TABLE IF NOT EXISTS `measure_log` (
  `id`                      BIGINT(20)    NOT NULL AUTO_INCREMENT COMMENT '로그 일련번호',
  `node_measure_id`         BIGINT(20)    NOT NULL                COMMENT '메저 일련번호 (node_measure.id 참조)',
  `measure_level_code`      VARCHAR(10)   NOT NULL DEFAULT '0'    COMMENT '로그 기록 시점의 레벨 (measure_level.code 참조)',
  `measure_log_target_code` VARCHAR(50)   NOT NULL                COMMENT '대상 유형 코드 (com_code.group_code=''measure_log_target_code'' 참조)',
  `measure_log_type_code`   VARCHAR(50)   NOT NULL                COMMENT '로그 유형 코드 (com_code.group_code=''measure_log_type_code'' 참조)',
  `ref_history_id`          BIGINT(20)    NOT NULL                COMMENT '참조 테이블의 history ID (measure_log_target_code로 테이블 매핑)',
  `actor_id`                VARCHAR(255)  NOT NULL                COMMENT '행위 수행자 ID',
  `comment`                 TEXT          DEFAULT NULL            COMMENT '추가 설명 (승인 관련 행위 시 필수)',
  `reg_id`                  VARCHAR(255)  NOT NULL DEFAULT 'SYSTEM' COMMENT '등록자 ID',
  `reg_dtm`                 DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '등록일시',
  PRIMARY KEY (`id`),
  KEY `idx_node_measure_id`         (`node_measure_id`),
  KEY `idx_measure_level_code`      (`measure_level_code`),
  KEY `idx_measure_log_target_code` (`measure_log_target_code`),
  KEY `idx_measure_log_type_code`   (`measure_log_type_code`),
  KEY `idx_ref_history_id`          (`ref_history_id`),
  KEY `idx_actor_id`                (`actor_id`),
  KEY `idx_reg_dtm`                 (`reg_dtm`),
  CONSTRAINT `fk_measure_log_measure` FOREIGN KEY (`node_measure_id`) REFERENCES `node_measure` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_measure_log_level`   FOREIGN KEY (`measure_level_code`) REFERENCES `measure_level` (`code`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='메저 통합 로그 테이블';
```

### 컬럼 설명

| 컬럼명 | 필수 여부 | 설명 |
|--------|----------|------|
| `id` | 자동 생성 | 로그 PK |
| `node_measure_id` | 필수 | 해당 로그가 속한 메저 ID |
| `measure_level_code` | 필수 | 로그 기록 시점의 메저 레벨 |
| `measure_log_target_code` | 필수 | 행위 대상 유형 (Measure / Task / Potential / Approval / Submission) |
| `measure_log_type_code` | 필수 | 행위 유형 코드 (등록 / 수정 / 상태 변경 등) |
| `ref_history_id` | 필수 | 상세 정보를 담고 있는 ref 테이블의 history row ID |
| `actor_id` | 필수 | 행위를 수행한 사용자 ID |
| `comment` | 조건부 | 승인 요청 / 재검토 시 필수, 그 외 선택 |
| `reg_dtm` | 자동 생성 | 로그 등록 일시 |

---

## 3. 로그 유형 코드 정의 (measure_log_type_code)

### 3-1. 대상 유형 코드 (measure_log_target_code)

| 코드 | 대상명 | 참조 테이블 |
|------|--------|------------|
| 00 | Measure | `node_measure_history` |
| 01 | Task | `measure_task_history` |
| 02 | Potential | `measure_potential_history` |
| 03 | Approval | `measure_approval_history` |
| 04 | Submission | `measure_submission` |

### 3-2. 로그 유형 코드 전체 정의 (measure_log_type_code)

#### 메저 (Measure)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 01 | 메저 등록 | Measure Create | 그 외 | 등록 | 00 · Measure | 선택 |
| 02 | 메저 정보수정 | Measure Update Info | identification | 수정 | 00 · Measure | 선택 |
| 05 | 메저 상태변경 | Measure Change Status | 그 외 | 상태 변경 | 00 · Measure | 선택 |
| 06 | 레벨 변경 | Level Changed | 그 외 | 레벨 변경 | 00 · Measure | 선택 |
| 07 | 메저 정보 등록 | Measure Info Create | identification | 등록 | 00 · Measure | 선택 |

#### 태스크 (Task)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 11 | 태스크 등록 | Task Create | task | 등록 | 01 · Task | 선택 |
| 12 | 태스크 수정 | Task Update | task | 수정 | 01 · Task | 선택 |

#### Potential

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 21 | Potential 등록 | Potential Create | potential | 등록 | 02 · Potential | 선택 |
| 22 | Potential 수정 | Potential Update | potential | 수정 | 02 · Potential | 선택 |

#### 레벨상향 승인 (Level Up Approval)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 31 | 레벨상향 승인 요청 | Level Up Request | 그 외 | 승인 | 03 · Approval | 필수 |
| 32 | 레벨상향 승인 | Level Up Approved | 그 외 | 승인 | 03 · Approval | 선택 |
| 33 | 레벨상향 승인재검토 | Level Up Re-review | 그 외 | 승인 | 03 · Approval | 필수 |
| 34 | 레벨상향 승인 취소 | Level Up Approved Cancelled | 그 외 | 승인 | 03 · Approval | 선택 |
| 35 | 레벨상향 승인 요청 취소 | Level Up Request Cancelled | 그 외 | 승인 | 03 · Approval | 선택 |

#### 제출 (Submission)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 41 | 제출완료 | Submission Completed | 그 외 | 제출 | 04 · Submission | 미사용 |

#### 드랍 승인 (Drop Approval)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 51 | 드랍 승인 요청 | Drop Request | 그 외 | 승인 | 03 · Approval | 필수 |
| 52 | 드랍 승인 | Drop Approved | 그 외 | 승인 | 03 · Approval | 선택 |
| 53 | 드랍 승인재검토 | Drop Re-review | 그 외 | 승인 | 03 · Approval | 필수 |
| 54 | 드랍 승인 요청 취소 | Drop Request Cancelled | 그 외 | 승인 | 03 · Approval | 선택 |

#### 권한이관 승인 (Transfer Approval)

| 코드 | 유형명 | 영문명 | 유형 1 | 유형 2 | target | comment |
|------|--------|--------|--------|--------|--------|---------|
| 61 | 권한이관 승인 요청 | Transfer Request | 그 외 | 승인 | 03 · Approval | 필수 |
| 62 | 권한이관 승인 | Transfer Approved | 그 외 | 승인 | 03 · Approval | 선택 |
| 63 | 권한이관 승인재검토 | Transfer Re-review | 그 외 | 승인 | 03 · Approval | 필수 |
| 64 | 권한이관 승인 요청 취소 | Transfer Request Cancelled | 그 외 | 승인 | 03 · Approval | 선택 |

---

## 4. 기록 시점 및 트리거 정책

### 4-1. 공통 원칙

- `measure_log`는 항상 ref 테이블(history 테이블)에 row가 생성된 이후에 기록된다.
- `ref_history_id`는 해당 시점에 생성된 ref 테이블의 `id`를 가리키며, **null을 허용하지 않는다.**
- `actor_id`는 모든 유형에서 필수이다.
- `comment`는 승인 요청 / 재검토 유형에서만 필수이며, 그 외는 선택이다.

### 4-2. 버전 관리 정책

ref 테이블의 `version` 컬럼은 아래 기준으로 관리된다.

| 구분 | version | 설명 |
|------|---------|------|
| 등록 시점 | v0 | 최초 row 생성. 버전 관리 대상 아님 |
| 수정 시점 | v1 이상 | act/fc 대상 필드 변경 시마다 증가 |

버전 관리가 적용되는 유형은 아래와 같다.

| 코드 | 유형명 | ref 테이블 | 버전 관리 |
|------|--------|------------|----------|
| 02 | 메저 정보수정 | node_measure_history | v1+ |
| 12 | 태스크 수정 | measure_task_history | v1+ |
| 22 | Potential 수정 | measure_potential_history | v1+ |

그 외 유형(01, 05, 06, 07, 11, 21 등)은 ref 테이블에 row를 생성하지만 version 컬럼은 관리하지 않는다.

### 4-3. 유형별 기록 시점

#### 메저 (Measure)

| 코드 | 기록 시점 |
|------|----------|
| 01 | 메저 최초 생성 완료 시 |
| 02 | update(act/fc) 화면에서 information 필드 수정 저장 시, 또는 mass upload로 il2 레벨에서 동일 필드 수정 시 |
| 05 | 메저 status 값 변경 시 |
| 06 | measure_level_code 변경 확정 시 |
| 07 | il1 → il2 전환 시 (identification 정보 최초 등록, version=null) |

#### 태스크 (Task)

| 코드 | 기록 시점 |
|------|----------|
| 11 | il1 → il2 전환 시 (태스크 최초 등록) |
| 12 | act/fc 대상 필드 변경 저장 시 |

#### Potential

| 코드 | 기록 시점 |
|------|----------|
| 21 | il1 → il2 전환 시 (Potential 최초 등록) |
| 22 | act/fc 대상 필드 변경 저장 시 |

#### 승인 (Approval — 레벨상향 / 드랍 / 권한이관 공통)

| 유형 2 세부 | 기록 시점 | comment |
|------------|----------|---------|
| 승인 요청 | 요청자가 승인 요청 제출 시 | 필수 |
| 승인 | 승인자가 승인 처리 시 | 선택 |
| 승인재검토 | 승인자가 재검토 반려 처리 시 | 필수 |
| 승인 취소 | 승인자가 승인 취소 처리 시 | 선택 |
| 승인 요청 취소 | 요청자가 승인 요청 취소 시 | 선택 |

#### 제출 (Submission)

| 코드 | 기록 시점 | comment |
|------|----------|---------|
| 41 | 메저 데이터 제출 완료 시 | 미사용 |

---

## 5. ref 테이블 연결 구조

`measure_log`는 행위의 메타 정보(누가, 언제, 어떤 행위를)만 기록하고, 행위의 상세 데이터는 `measure_log_target_code`로 매핑되는 ref 테이블에서 조회한다.

### 5-1. target 코드별 ref 테이블 매핑

| measure_log_target_code | ref 테이블 | 비고 |
|-------------------------|------------|------|
| 00 · Measure | `node_measure_history` | 메저 기본 정보 / 상태 / 레벨 이력 |
| 01 · Task | `measure_task_history` | 태스크 이력 |
| 02 · Potential | `measure_potential_history` | Potential 이력 |
| 03 · Approval | `measure_approval_history` | 레벨상향 / 드랍 / 권한이관 승인 이력 |
| 04 · Submission | `measure_submission` | 제출 이력 |

### 5-2. 연결 흐름

```
행위 발생
  │
  ├─ ref 테이블에 history row 생성
  │     └─ ref_history_id = 생성된 row의 id
  │
  └─ measure_log에 로그 row 생성
        ├─ node_measure_id     : 메저 ID
        ├─ measure_level_code  : 현재 레벨
        ├─ measure_log_target_code : 대상 유형 (00~04)
        ├─ measure_log_type_code   : 행위 유형 (01~64)
        ├─ ref_history_id      : ref 테이블 row ID
        ├─ actor_id            : 행위 수행자
        └─ comment             : 승인 요청/재검토 시 필수
```

### 5-3. ref 테이블별 버전 관리 여부

| ref 테이블 | version 컬럼 관리 | 적용 유형 |
|------------|------------------|----------|
| `node_measure_history` | 조건부 — 02번(정보수정)만 v1+ 관리, 나머지(01/05/06/07)는 version 없음 | 01, 02, 05, 06, 07 |
| `measure_task_history` | 조건부 — 12번(수정)만 v1+ 관리, 11번(등록)은 v0 | 11, 12 |
| `measure_potential_history` | 조건부 — 22번(수정)만 v1+ 관리, 21번(등록)은 v0 | 21, 22 |
| `measure_approval_history` | 미사용 | 31~35, 51~54, 61~64 |
| `measure_submission` | 미사용 | 41 |

---

## 6. 조회 조건 정의

`measure_log` 목록 조회 화면에서 제공하는 필터 조건은 아래와 같다.

| 필터명 | 매핑 컬럼 | 타입 | 설명 |
|--------|----------|------|------|
| 일시 (from) | `reg_dtm` | date range | 로그 등록일 시작일 |
| 일시 (to) | `reg_dtm` | date range | 로그 등록일 종료일 |
| 단계 | `measure_level_code` | select | 로그 기록 시점의 메저 레벨. 전체 선택 시 조건 미적용 |
| 유형 1 | `measure_log_type_code` (그룹) | select | identification / task / potential / 그 외. 전체 선택 시 조건 미적용 |
| 유형 2 | `measure_log_type_code` (세부) | select | 등록 / 수정 / 상태 변경 / 레벨 변경 / 승인 / 제출. 전체 선택 시 조건 미적용 |
| 키워드 | `actor_id`, `comment` | text search | 사용자 ID 또는 코멘트 텍스트 부분 검색 |

### 필터 조건 간 관계

- 일시 범위는 양쪽 모두 선택하거나 한쪽만 선택할 수 있다.
- 단계 / 유형 1 / 유형 2는 독립적으로 적용되며 AND 조건으로 결합된다.
- 유형 1과 유형 2는 함께 선택 시 해당 조합에 속하는 `measure_log_type_code`만 조회된다.
- 키워드는 `actor_id` OR `comment` 대상으로 부분 일치(LIKE) 검색한다.

### 유형 1 / 유형 2 코드 관리 정책

유형 1 / 유형 2는 DB 코드 테이블에 저장되지 않으며, **백엔드에서 직접 관리**한다.

조회 시 백엔드는 선택된 유형 1 / 유형 2 값을 기준으로 해당하는 `measure_log_type_code` 목록을 내부적으로 매핑한 뒤, 아래와 같이 조건절에 적용한다.

```sql
-- 예시: 유형 1 = identification, 유형 2 = 수정 선택 시
WHERE measure_log_type_code IN ('02')

-- 예시: 유형 1 = 그 외, 유형 2 = 승인 선택 시
WHERE measure_log_type_code IN ('31', '32', '33', '34', '35', '51', '52', '53', '54', '61', '62', '63', '64')

-- 예시: 유형 1 = task, 유형 2 = 전체 선택 시
WHERE measure_log_type_code IN ('11', '12')
```
