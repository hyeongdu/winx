# SysLog 기록 대상 참조 (메뉴·액션·상세 유형별)

- **measureId / measureName**: Measure 연동 로그인 경우만 존재. 비어 있으면 `null` 또는 미기입.
- **메뉴(menuName)**: 화면/기능 구분. 일부 로그에서는 생략.
- **액션타입(actionType) / 액션라벨(actionLabel)**: 요청·승인·수정 등 행위 구분.
- **상세(details)**: 구체적 변경/대상 설명. 각 유형별 **details 파라미터(형식)** 에 맞춰 전달할 값을 조합한 문자열로 저장한다. 개발 시 테이블의 "details 파라미터(형식)" 열을 참고해 넘겨줄 파라미터를 지정하면 된다.

---

## 1. Tree (노드)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | Tree | create | 생성 | 노드타입 | Module 생성 |
| (없음) | Tree | create | 생성 | 노드타입 | Tree: Workstream |
| (없음) | Tree | create | 생성 | 노드타입 | Tree: Project |
| (없음) | Tree | create | 생성 | 노드타입 | Tree: Initiative |
| (없음) | Tree | delete | 삭제 | 노드타입 | Tree: Module |
| (없음) | Tree | update | 수정 | 구분, 노드타입, 노드명 | Tree: 노드명변경(Module, 청소기 사업개선) |
| (없음) | Tree | update | 수정 | 구분, 노드타입, 노드명 | Tree: 노드이동(Workstream, LG마그나 사업개선) |
| (없음) | Tree | update | 수정 | 구분, 노드타입, 노드명 | Tree: 노드복구(Project, 전사 고정비 효율화) |
| (없음) | Tree | update | 수정 | 구분, 노드타입, 노드명 | Tree: staffing(Module, 청소기 사업개선) |

- **노드타입**: `Module` \| `Workstream` \| `Project` \| `Initiative` \| `Measure`
- **update 구분**: `노드명변경` \| `노드이동` \| `노드복구` \| `staffing`
- **기록 대상**: 노드 타입(Module/Workstream/Project/Initiative/Measure) 생성·삭제·복구, 수정.
- **수정 시 상세**: 노드명변경(레벨명, 노드이름), 노드이동(레벨명, 노드이름), 노드복구(레벨명, 노드이름), staffing(레벨명, 노드이름).

---

## 2. 사업 카드

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (사업 카드) | create | 생성 | (고정 또는 사업명) | 사업 카드: 사업 |
| (없음) | (사업 카드) | update | 수정 | 수정유형 | 사업 카드: 사업명수정 |
| (없음) | (사업 카드) | update | 수정 | 수정유형 | 사업 카드: 배경이미지 수정 |
| (없음) | (사업 카드) | delete | 삭제 | (고정 또는 사업명) | 사업 카드: 사업 |

- **기록 대상**: 사업 추가·삭제, 수정(사업명수정 / 배경이미지 수정).

---

## 3. Process (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | update | 수정 | 수정대상 | Information Fields |
| O | O | update | 수정 | 수정대상 | Task |
| O | O | update | 수정 | 수정대상 | Potential |
| O | O | update | 수정 | 수정대상 | Financial Effect |
| O | O | update | 수정 | 수정대상 | Implementation |
| O | O | request-cancel | 요청 취소 | 상세문구 | IL2 레벨상향 요청 취소 |

- **수정대상**: `Information Fields` \| `Task` \| `Potential` \| `Financial Effect` \| `Implementation`

- **기록 대상**: Information Fields / Task / Potential 수정, PMO 직접 수정(Financial Effect, Implementation), 요청 취소.
- **menuName**: `Process`.

---

## 4. Update(Act/Fc) (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | update | 수정 | 수정대상 | Measure |
| O | O | update | 수정 | 수정대상 | Task |
| O | O | update | 수정 | 수정대상 | Potential |
| O | O | update | 수정 | 수정대상 | Information Fields |
| O | O | update | 수정 | 수정대상 | Task 담당자 |

- **수정대상**: `Measure` \| `Task` \| `Potential` \| `Information Fields` \| `Task 담당자` 등

- **기록 대상**: Information Fields / Task / Potential 수정, Measure 종료·Drop 관련 수정.
- **menuName**: `Update(Act/Fc)`.

---

## 5. Monthly Submission (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | update | 수정 | (고정: Measure) | Measure |

- **기록 대상**: Measure 제출(월간 제출).
- **menuName**: `Monthly Submission`.

---

## 6. My Approvals (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | approve | 승인 | 상세문구 | IL1 레벨상향 |
| O | O | approve | 승인 | 상세문구 | IL2 레벨상향 |
| O | O | approve | 승인 | 상세문구 | IL2 Drop |
| O | O | approve | 승인 | 상세문구 | 권한 이관 |
| O | O | recheck | 재검토 | 상세문구 | IL1 레벨상향 |
| O | O | recheck | 재검토 | 상세문구 | IL2 레벨상향 |
| O | O | approval-cancel | 승인 취소 | 상세문구 | IL1 레벨상향 승인 취소 |

- **상세문구**: `IL1 레벨상향` \| `IL2 레벨상향` \| `IL3 레벨상향` \| `IL4 레벨상향` \| `IL2 Drop` \| `IL3 Drop` \| `IL4 Drop` \| `권한 이관` 등

- **기록 대상**: 승인, Drop 승인, 권한 이관 승인, 재검토, 승인 취소.
- **menuName**: `My Approvals`.

---

## 7. 권한 이관 신청 (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | request | 요청 | (고정: 권한 이관) | 권한 이관 |

- **기록 대상**: 권한 이관 요청.

---

## 8. 레벨상향/ Drop 요청 (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | O | request | 요청 | 상세문구 | IL1 레벨상향 |
| O | O | request | 요청 | 상세문구 | IL2 레벨상향 |
| O | O | request | 요청 | 상세문구 | IL3 레벨상향 |
| O | O | request | 요청 | 상세문구 | IL4 레벨상향 |
| O | O | request | 요청 | 상세문구 | IL2 Drop |
| O | O | request | 요청 | 상세문구 | IL3 Drop |
| O | O | request | 요청 | 상세문구 | IL4 Drop |

- **상세문구**: `IL1 레벨상향` \| `IL2 레벨상향` \| `IL3 레벨상향` \| `IL4 레벨상향` \| `IL2 Drop` \| `IL3 Drop` \| `IL4 Drop`

---

## 9. Measure 생성·수정·삭제 (Measure 연동)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| O | (없음) | create | 생성 | (고정: Measure 생성) | Measure 생성 |
| O | O | update | 수정 | 필드명 또는 "필드명: 값" | Measure Name: 청소기 사업개선 Measure 1 |
| O | O | update | 수정 | 수정대상 | Measure Type |
| O | O | update | 수정 | 수정대상 | Account |
| O | O | update | 수정 | 수정대상 | Frequency: Recurring |
| O | O | update | 수정 | 수정대상 | Staffing |
| O | O | delete | 삭제 | 삭제대상 | Measure |
| O | O | delete | 삭제 | 삭제대상 | Task: T-1001 |

- **수정대상**: `Measure Name` \| `Measure Type` \| `Account` \| `Frequency` \| `Staffing` 등

---

## 10. User Information

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (User Information) | create | 생성 | 사용자명, 부서 | User Information: 정다은 / 경영기획팀 |
| (없음) | (User Information) | update | 수정 | 사용자명, 부서 또는 수정항목 | User Information: 이영희 / 재무팀 |
| (없음) | (User Information) | update | 수정 | 수정항목 | User Information: 부서 |
| (없음) | (User Information) | delete | 삭제 | 사용자명, 부서 | User Information: 최지영 / 재무팀 |
| (없음) | (User Information) | delete | 삭제 | 사용자명, userId | User Information: 한지우 (user8) |

- **기록 대상**: User 생성·수정·삭제. 수정 시 상세: 사용자 이름 / 부서 등.

---

## 11. Setting

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Setting) | update | 수정 | 설정항목 | Setting: 마감일정 |
| (없음) | (Setting) | update | 수정 | 설정항목 | Setting: Freezing |
| (없음) | (Setting) | update | 수정 | 설정항목 | Setting: 마감 기준월 |
| (없음) | (Setting) | update | 수정 | 설정항목 | Setting: Unfreezing |
| (없음) | (Setting) | delete | 삭제 | 설정항목 | Setting: Freezing |

- **설정항목**: `마감일정` \| `Freezing` \| `마감 기준월` \| `Unfreezing`

- **기록 대상**: 마감일정, Freezing, 마감 기준월, Unfreezing 설정·삭제.

---

## 12. Lookup Table

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Lookup Table) | create | 생성 | 테이블명 | Lookup Table: Measure Type |
| (없음) | (Lookup Table) | update | 수정 | 테이블명 | Lookup Table: Account |
| (없음) | (Lookup Table) | delete | 삭제 | 테이블명 | Lookup Table: Measure Type |

- **테이블명**: 룩업 테이블/코드 그룹명 (예: Measure Type, Account)

- **기록 대상**: 코드(룩업) 추가·수정·삭제.

---

## 13. Notice

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Notice) | create | 생성 | 제목 또는 상세문구 | Notice: 2025년 1월 월간 제출 안내 |
| (없음) | (Notice) | update | 수정 | (고정 또는 제목) | Notice |
| (없음) | (Notice) | delete | 삭제 | 제목 또는 상세문구 | Notice: 2024년 연말 제출 안내 |

- **기록 대상**: 공지사항 등록·수정·삭제.

---

## 14. FX Rate

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (FX Rate) | update | 수정 | (고정: FX Rate) | FX Rate |

- **기록 대상**: 환율 수정.

---

## 15. Target Upload

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Target Upload) | update | 수정 | (고정: Target Upload) | Target Upload |

- **기록 대상**: Target 업로드.

---

## 16. Mass Upload

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Mass Upload) | create | 생성 | 대상, 파일명 | Mass Upload: Measure measures_2025.xlsx |

- **기록 대상**: 대량 업로드.

---

## 17. Archiving

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Archiving) | create | 생성 | 생성시각 | Archiving: 2025-01-14 09:50:00 |

- **기록 대상**: Archive 생성.

---

## 18. Report Download

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Report Download) | update | 수정 | 동작 | Report Download: 즐겨찾기 |
| (없음) | (Report Download) | delete | 삭제 | 리포트명 | Report Download: IL별 현황 |

- **기록 대상**: 즐겨찾기 저장·삭제.

---

## 19. FAQ

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (FAQ) | create | 생성 | 제목 또는 카테고리 | FAQ: Measure 등록 방법 |
| (없음) | (FAQ) | update | 수정 | (고정 또는 제목) | FAQ |
| (없음) | (FAQ) | delete | 삭제 | 제목 | FAQ: 이전 버전 안내 |

- **기록 대상**: FAQ/카테고리 등록·수정·삭제.

---

## 20. 기본 정보 변경

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (기본 정보 변경) | update | 수정 | 수정항목 | 기본 정보 변경: 프로필 |

- **기록 대상**: 프로필 수정.

---

## 21. Submission Monitoring

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | (Submission Monitoring) | update | 수정 | 건수 또는 상세문구 | Submission Monitoring: 15건 |

- **기록 대상**: 일괄 메일 발송 등.

---

## 22. System (로그인/로그아웃)

| measureId / measureName | 메뉴 | 액션타입 | actionLabel | details 파라미터(형식) | 상세 내용 예시 |
|-------------------------|------|----------|-------------|------------------------|----------------|
| (없음) | System | login | 로그인 | (고정: System: 로그인) | System: 로그인 |
| (없음) | System | logout | 로그아웃 | (고정: System: 로그아웃) | System: 로그아웃 |

- **기록 대상**: 로그인, 로그아웃.

---

## 액션타입(actionType) 일람

| actionType | actionLabel | 비고 |
|------------|-------------|------|
| login | 로그인 | System |
| logout | 로그아웃 | System |
| create | 생성 | 노드/Measure/사업/User/공지/FAQ 등 |
| update | 수정 | 전반 |
| delete | 삭제 | 노드/Measure/사업/User/설정 등 |
| request | 요청 | 레벨상향, Drop, 권한 이관 |
| approve | 승인 | My Approvals |
| recheck | 재검토 | My Approvals |
| request-cancel | 요청 취소 | Process |
| approval-cancel | 승인 취소 | My Approvals |
