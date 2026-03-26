# Measure Log 시각화 다이어그램

> 최초 작성일: 2026-03-26
> 관련 문서: `measure_log_policy.md`, `measure_log_orchestration_design.md`, `measure_log_dashboard.md`

---

## 1. 전체 아키텍처 — 레이어 구조

```mermaid
graph TD
    subgraph DomainServices["도메인 서비스 계층"]
        MS["Measure 계열\n(NodeMeasureCommandService 등)"]
        TS["Task 계열\n(TaskExecutionSaveService 등)"]
        PS["Potential 계열\n(PotentialExecutionSaveService 등)"]
        AS["Approval 계열\n(LevelUpApprovalRequestCommandService 등)"]
        SS["Submission / MassUpload\n(MeasureSubmissionService 등)"]
    end

    subgraph Orchestration["오케스트레이션 계층 (measurelog)"]
        UC["MeasureUnifiedLogUseCase\n(인터페이스)"]
        ORC["MeasureUnifiedLogOrchestrator"]
        CONV["Converter 계층\nMeasure / Task / Potential / Approval"]
        VR["VersionResolver\nNodeMeasure / Potential / Task"]
    end

    subgraph Persistence["영속성 계층"]
        HW["HistoryWriter"]
        LW["MeasureLogWriter"]
    end

    subgraph DB["DB 테이블"]
        ML[("measure_log")]
        NMH[("node_measure_history")]
        MTH[("measure_task_history")]
        MPH[("measure_potential_history")]
        MAH[("measure_approval_history")]
        MSB[("measure_submission")]
    end

    MS & TS & PS & AS & SS -->|UseCase 호출| UC
    UC --> ORC
    ORC --> CONV
    ORC --> VR
    ORC --> HW
    ORC --> LW
    HW --> NMH & MTH & MPH & MAH & MSB
    LW --> ML
    ML -->|ref_history_id| NMH & MTH & MPH & MAH & MSB
```

---

## 2. measure_log 저장 흐름 (단건 이벤트)

```mermaid
sequenceDiagram
    participant SVC as 도메인 서비스
    participant ORC as MeasureUnifiedLogOrchestrator
    participant VR as VersionResolver
    participant HW as HistoryWriter
    participant LW as MeasureLogWriter

    SVC->>ORC: UseCase 호출 (nodeMeasureId, actorId, payload)
    ORC->>ORC: UnifiedMeasureLogType 선택
    ORC->>VR: version 계산 요청 (버전 관리 유형만)
    VR-->>ORC: version 값 반환 (v0 / v1+ / NULL)
    ORC->>HW: history entity 저장 (ref 테이블)
    HW-->>ORC: ref_history_id 반환

    alt saveHistoryAndLog
        ORC->>LW: measure_log 저장 (ref_history_id 포함)
        LW-->>ORC: 완료
    else saveHistoryOnly
        ORC->>ORC: measure_log 저장 생략
    end
```

---

## 3. measure_log 테이블 ↔ ref 테이블 연결 구조

```mermaid
erDiagram
    measure_log {
        BIGINT id PK
        BIGINT node_measure_id FK
        VARCHAR measure_level_code
        VARCHAR measure_log_target_code
        VARCHAR measure_log_type_code
        BIGINT ref_history_id
        VARCHAR actor_id
        TEXT comment
        DATETIME reg_dtm
    }

    node_measure_history {
        BIGINT id PK
        BIGINT node_measure_id FK
        INT version
        VARCHAR measure_change_type_code
    }

    measure_task_history {
        BIGINT id PK
        BIGINT node_measure_id FK
        INT version
    }

    measure_potential_history {
        BIGINT id PK
        BIGINT node_measure_id FK
        INT version
    }

    measure_approval_history {
        BIGINT id PK
        BIGINT node_measure_id FK
    }

    measure_submission {
        BIGINT id PK
        BIGINT node_measure_id FK
    }

    measure_log ||--o{ node_measure_history : "target=00, ref_history_id"
    measure_log ||--o{ measure_task_history : "target=01, ref_history_id"
    measure_log ||--o{ measure_potential_history : "target=02, ref_history_id"
    measure_log ||--o{ measure_approval_history : "target=03, ref_history_id"
    measure_log ||--o{ measure_submission : "target=04, ref_history_id"
```

---

## 4. 로그 유형 코드 분류 체계

```mermaid
mindmap
  root((measure_log_type_code))
    Measure<br/>target 00
      01 메저 등록
      02 메저 정보수정<br/>version v1+
      05 메저 상태변경
      06 레벨 변경
      07 메저 정보 등록<br/>version v0
    Task<br/>target 01
      11 태스크 등록<br/>version v0
      12 태스크 수정<br/>version v1+
    Potential<br/>target 02
      21 Potential 등록<br/>version v0
      22 Potential 수정<br/>version v1+
    Approval<br/>target 03
      Level Up 31-35
        31 승인 요청
        32 승인
        33 승인재검토
        34 승인 취소
        35 요청 취소
      Drop 51-54
        51 승인 요청
        52 승인
        53 승인재검토
        54 요청 취소
      Transfer 61-64
        61 승인 요청
        62 승인
        63 승인재검토
        64 요청 취소
    Submission<br/>target 04
      41 제출완료
```

---

## 5. 승인 흐름 상태 다이어그램 (Level Up / Drop / Transfer 공통)

```mermaid
stateDiagram-v2
    [*] --> 대기중 : 기본 상태

    대기중 --> 승인요청중 : 요청자 승인 요청 제출\n(31/51/61 — comment 필수)

    승인요청중 --> 승인완료 : 승인자 승인 처리\n(32/52/62)
    승인요청중 --> 재검토반려 : 승인자 재검토 반려\n(33/53/63 — comment 필수)
    승인요청중 --> 대기중 : 요청자 요청 취소\n(35/54/64)

    승인완료 --> 승인취소됨 : 승인자 승인 취소\n(34 — Level Up만 해당)

    재검토반려 --> 승인요청중 : 요청자 재요청
    재검토반려 --> 대기중 : 요청 포기

    승인완료 --> [*]
    승인취소됨 --> 대기중
```

---

## 6. node_measure_history version 결정 흐름

```mermaid
flowchart TD
    A[수정 이벤트 발생] --> B{measure_level_code\n≥ IL2?}
    B -- No --> C[version = NULL 저장]
    B -- Yes --> D{버전 관리 대상 필드\n수정됨?}

    D -- No --> C
    D -- Yes --> E["version = MAX(version) + 1"]

    subgraph 버전관리대상필드["버전 관리 대상 필드"]
        F["description\nmeasure_frequency_code\nmeasure_customized_code\nassumption_of_measure"]
    end

    E --> G[node_measure_history 저장\nis_changed_* 플래그 설정]
    C --> G
    G --> H[measure_log 저장\nref_history_id 연결]
```

---

## 7. 오케스트레이션 패키지 구조

```mermaid
graph LR
    subgraph measurelog["com.lge.winx.biz.measure.measurelog"]
        subgraph app["application"]
            UC2["MeasureUnifiedLogUseCase.java"]
            ORC2["MeasureUnifiedLogOrchestrator.java"]
            subgraph conv["converter"]
                C1["MeasureLogHistoryConverter"]
                C2["measure/*.java"]
                C3["task/*.java"]
                C4["potential/*.java"]
                C5["approval/*.java"]
            end
            subgraph comp["component"]
                VR2["NodeMeasureHistoryVersionResolver"]
                VR3["MeasureHistoryVersionResolver"]
            end
        end
        subgraph domain["domain"]
            E1["UnifiedMeasureLogType.java"]
        end
        subgraph pers["persistence"]
            P1["HistoryWriter.java"]
            P2["MeasureLogWriter.java"]
        end
    end

    UC2 --> ORC2
    ORC2 --> conv
    ORC2 --> comp
    ORC2 --> pers
    domain --> app
```

---

## 8. API → 로그 코드 매핑 요약

```mermaid
flowchart LR
    subgraph NodeMeasure["Node Measure API"]
        A1["POST /save/il2\n→ 02"]
        A2["POST /temporary/il1\n→ 02"]
        A3["POST /node-measures\n→ 01"]
        A4["POST /save/execution/tasks\n→ 11 / 12"]
        A5["POST /save/execution/potentials\n→ 21 / 22"]
        A6["POST /save/drop\n→ 05"]
        A7["POST /save/complete\n→ 05"]
    end

    subgraph Approval["Approval API"]
        B1["requests/level-up → 31"]
        B2["approver/level-up/approve → 32"]
        B3["approver/level-up/reject → 33"]
        B4["approver/level-up/approval-cancel → 34"]
        B5["request-cancel/level-up → 35"]
        B6["requests/drop → 51"]
        B7["requests/owner-transfer → 61"]
    end

    subgraph Other["기타 API"]
        C1["POST /submit → 41"]
        C2["POST /mass-upload → 02,07,11,12,21,22"]
    end

    A1 & A2 & A3 & A4 & A5 & A6 & A7 --> ML[("measure_log")]
    B1 & B2 & B3 & B4 & B5 & B6 & B7 --> ML
    C1 & C2 --> ML
```