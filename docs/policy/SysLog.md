# 시스템 로그(SysLog) 데이터 수신 및 저장 규격

각 메뉴별로 **어떤 데이터를 받아오는지**, **어떻게 저장하는지** 정리한 문서입니다.

---

## 공통 사항

- **regId**: 모든 로그에 `ContextInfoUtil.getContextMemberNoToString()` 값 저장.
- **log_detail / log_detail_en**: 화면 상세 내용 컬럼. 아래 각 로그별 규격 참고.
- **nodeBusinessId / nodeMeasureId**: 메뉴별로 필수/선택/미사용이 다름. 아래 표 참고.

---

## 1. Tree (00)

| 항목 | 내용 |
|------|------|
| **UseCase** | `TreeSystemLogUseCase` |
| **받는 데이터** | `SysLogTreeDetailKindCode kind`, `SysLogTreeNodeTypeCode nodeType`, `String nodeName`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 요청값 그대로 저장 |
| **상세 저장** | kind에 따라 액션(CREATE/DELETE/UPDATE) 분기 후, nodeType·nodeName 등으로 log_detail 조합 |

---

## 2. 사업 카드 / Business Card (01)

| 항목 | 내용 |
|------|------|
| **UseCase** | `BusinessCardCreateSystemLogUseCase`, `BusinessCardUpdateSystemLogUseCase` |
| **받는 데이터 (생성)** | `Long nodeBusinessId`, `String nodeBusinessName` |
| **받는 데이터 (수정)** | `List<SysLogBusinessCardDetailCode> details`, `Long nodeBusinessId`, `String nodeBusinessName` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | 생성: 사업명 등 / 수정: details enum 기반 log_detail 조합 |

---

## 3. Process (02)

| 항목 | 내용 |
|------|------|
| **UseCase** | `ProcessRequestSystemLogUseCase`, `ProcessRequestCancelSystemLogUseCase`, `ProcessTemporarySaveSystemLogUseCase` |
| **받는 데이터 (요청)** | `MeasureLevelCode level`, `ApprovalRequestTypeCode requestType`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **받는 데이터 (요청 취소)** | `MeasureLevelCode level`, `ApprovalRequestTypeCode requestType`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **받는 데이터 (임시저장)** | `ProcessTemporarySaveDetailCode detail`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 요청값 그대로 저장 |
| **상세 저장** | 요청: "ILn" + requestType(레벨상향/Drop) / 요청취소: "ILn 레벨상향 요청 취소" 등 / 임시저장: detail enum 표시명 |

---

## 4. Update(Act/Fc) (03)

| 항목 | 내용 |
|------|------|
| **UseCase** | `UpdateActFcSystemLogUseCase` |
| **받는 데이터** | `SystemLogActionTypeCode actionType`, `UpdateActFcDetailCode detail`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 요청값 그대로 저장 |
| **상세 저장** | detail enum의 displayName / displayNameEn → log_detail, log_detail_en |

---

## 5. Monthly Submission (04)

| 항목 | 내용 |
|------|------|
| **UseCase** | `MonthlySubmissionSystemLogUseCase` |
| **받는 데이터** | `int month`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 요청값 그대로 저장 |
| **상세 저장** | month로 `MonthlySubmissionDetailCode` 결정 후 displayName / displayNameEn 저장 |

---

## 6. My Approvals (05)

| 항목 | 내용 |
|------|------|
| **UseCase** | `MyApprovalsApproveSystemLogUseCase`, `MyApprovalsRecheckSystemLogUseCase`, `MyApprovalsApprovalCancelSystemLogUseCase`, `MyApprovalsExcelDownloadSystemLogUseCase` |
| **받는 데이터 (승인/재검토)** | `MeasureLevelCode level`, `ComApprovalTypeCode approvalType`, `Long nodeBusinessId`, `Long nodeMeasureId` (권한 이관 시 level은 null) |
| **받는 데이터 (승인 취소)** | `MeasureLevelCode level`, `ApprovalRequestTypeCode requestType`, `Long nodeBusinessId`, `Long nodeMeasureId` |
| **받는 데이터 (엑셀 다운로드)** | `Long nodeBusinessId` 만 (nodeMeasureId 미사용) |
| **nodeBusinessId** | 요청값 그대로 저장 (엑셀다운로드는 nodeMeasureId null) |
| **nodeMeasureId** | 승인/재검토/승인취소: 요청값 저장 / 엑셀다운로드: null |
| **상세 저장** | 승인·재검토: "권한 이관" 또는 "ILn 레벨 상향" 등 approvalType+level 조합 / 승인취소: "ILn 레벨상향 승인 취소" 등 / 엑셀: "엑셀 다운로드" |

---

## 7. 권한 이관 신청 / Authority Transfer Request (06)

| 항목 | 내용 |
|------|------|
| **UseCase** | `AuthorityTransferRequestSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `Long nodeMeasureId` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 요청값 그대로 저장 |
| **상세 저장** | `ApprovalRequestTypeCode.AUTHORITY_CHANGE` → "권한이관" / "Authority Transfer" 고정 |

---

## 7-1. Measure List (07) — 로그 기록 화면 형식

로그 기록 화면에 **순번, 일시, 사용자, Measure ID, Measure Name, 메뉴, 액션 타입, 상세 내용, IP** 형태로 노출되도록 저장한다.

| 화면 컬럼 | 저장/보강 방식 |
|-----------|----------------|
| **순번** | DB id 자동 채번 (표시 시 1부터 순번) |
| **일시** | `reg_dtm` (저장 시점 `AppClock.nowDateTime()`) |
| **사용자** | `reg_id` → 조회 시 사용자 이름·소속 팀 등 보강 (SystemLogListItemEnricher) |
| **Measure ID** | `node_measure_id` 저장 → 조회 시 `NodeMeasure.trackingId` (예: M-1005) 로 표시 |
| **Measure Name** | `node_measure_id` 저장 → 조회 시 `NodeMeasure.name` 로 표시 |
| **메뉴** | `system_log_menu_type_code` = **07** (MEASURE). com_code로 "Measure List" 등 표시명 노출 |
| **액션 타입** | `system_log_action_type_code` (예: 엑셀다운로드 12, Drop·종료는 com_code에 등록된 코드 사용) |
| **상세 내용** | `log_detail` / `log_detail_en` (예: "엑셀 다운로드", "PMO Drop", "Measure 종료") |
| **IP** | `ip` (저장 시 `ContextInfoUtil.getClientIp()` 또는 요청값) |

- **regId**: `ContextInfoUtil.getContextMemberNoToString()` 저장 (미제공 시 "SYSTEM").
- **nodeBusinessId**: 해당 Measure의 사업 ID 저장 (목록/필터 시 사용).
- Measure 미관련 액션(예: 엑셀 다운로드만)인 경우 `node_measure_id` / `node_measure_name` 은 null 가능하며, 화면에는 "-" 등으로 표시.

---

## 8. User Information (08)

| 항목 | 내용 |
|------|------|
| **UseCase** | `UserInformationCrudSystemLogUseCase`, `UserInformationExcelSystemLogUseCase` |
| **받는 데이터 (생성/수정/삭제)** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType`, `String userName`, `String positionKo`, `String positionEn` |
| **받는 데이터 (엑셀)** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType` (EXCEL_DOWNLOAD 또는 EXCEL_UPLOAD) |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | Crud: "사용자이름 직책" 포맷(userName + positionKo/En) / 엑셀: actionType.getName(), getNameEn() |

---

## 9. Setting (09)

| 항목 | 내용 |
|------|------|
| **UseCase** | `SettingSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType`, `SettingDetailCode settingValue` |
| **nodeBusinessId** | 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | settingValue enum의 displayName / displayNameEn (예: 마감일정, Freezing, 마감 기준월) |

---

## 10. Lookup Table (10)

| 항목 | 내용 |
|------|------|
| **UseCase** | `LookupTableSystemLogUseCase` |
| **받는 데이터** | `SystemLogActionTypeCode actionType`, `LookupTableDetailCode itemName` |
| **nodeBusinessId** | 미사용(null) — 전사 공통 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | itemName enum의 displayName / displayNameEn (예: Account, Measure Type, Frequency) |

---

## 11. Notice (11)

| 항목 | 내용 |
|------|------|
| **UseCase** | `NoticeSystemLogUseCase` |
| **받는 데이터** | `SystemLogActionTypeCode actionType`, `String noticeTitle`, `Long nodeBusinessId` |
| **nodeBusinessId** | 1개 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | noticeTitle 그대로 log_detail, log_detail_en에 동일 저장 |

---

## 12. FX Rate (12)

| 항목 | 내용 |
|------|------|
| **UseCase** | `FxRateSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType` (CREATE 또는 UPDATE) |
| **nodeBusinessId** | 요청값 저장 (null 가능 — null이면 전체 사업부 적용 의미) |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | "Fx Rate" + " " + actionType.getName() / getNameEn() (예: Fx Rate 생성, Fx Rate 수정) |

---

## 13. Target Upload (13)

| 항목 | 내용 |
|------|------|
| **UseCase** | `TargetUploadSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType` (CREATE, UPDATE, EXCEL_DOWNLOAD) |
| **nodeBusinessId** | 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | actionType.getName() / getNameEn() 만 (예: 생성, 수정, 엑셀다운로드) |

---

## 14. Mass Upload (14)

| 항목 | 내용 |
|------|------|
| **UseCase** | `MassUploadSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `String uploadedFileName` |
| **nodeBusinessId** | 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | uploadedFileName 그대로 log_detail, log_detail_en에 저장 (예: Measure measures_2025.xlsx) |

---

## 15. Archiving (15)

| 항목 | 내용 |
|------|------|
| **UseCase** | `ArchivingSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId` |
| **nodeBusinessId** | 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | actionType(CREATE).getName() / getNameEn() → "생성" / "Create" |

---

## 16. Report Download (16)

| 항목 | 내용 |
|------|------|
| **UseCase** | `ReportDownloadSystemLogUseCase` |
| **받는 데이터** | `Long nodeBusinessId`, `SystemLogActionTypeCode actionType` (CREATE, UPDATE, DELETE, EXCEL_DOWNLOAD) |
| **nodeBusinessId** | 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | CREATE/UPDATE/DELETE → "즐겨찾기 " + actionType name / EXCEL_DOWNLOAD → actionType name 만 |

---

## 17. FAQ (17)

| 항목 | 내용 |
|------|------|
| **UseCase** | `FaqSystemLogUseCase` |
| **받는 데이터** | `SystemLogActionTypeCode actionType`, `String questionTitle` |
| **nodeBusinessId** | 미사용(null) |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | questionTitle 그대로 log_detail, log_detail_en에 저장 |

---

## 18. 기본 정보 변경 / Profile (18)

| 항목 | 내용 |
|------|------|
| **UseCase** | `ProfileSystemLogUseCase` |
| **받는 데이터** | 없음 — `save()` 무인자 |
| **nodeBusinessId** | 미사용(null) |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | "프로필" / "Profile" 고정, 액션은 UPDATE 고정 |

---

## 19. Submission Monitoring (19)

| 항목 | 내용 |
|------|------|
| **UseCase** | `SubmissionMonitoringUpdateSystemLogUseCase`, `SubmissionMonitoringExcelDownloadSystemLogUseCase` |
| **받는 데이터 (수정)** | `Long nodeBusinessId`, `int sendMailCount` |
| **받는 데이터 (엑셀다운로드)** | `Long nodeBusinessId` |
| **nodeBusinessId** | 필수, 요청값 그대로 저장 |
| **nodeMeasureId** | 미사용(null) |
| **상세 저장** | 수정: "일괄 메일 발송: #n 건" / "Batch mail sent: #n" (n = sendMailCount) / 엑셀: SystemLogActionTypeCode.EXCEL_DOWNLOAD.getName(), getNameEn() |

---

## 참고: 공통 Enum 및 타입

- **SystemLogActionTypeCode**: CREATE, UPDATE, DELETE, REQUEST, APPROVE, RECHECK, APPROVAL_CANCEL, EXCEL_DOWNLOAD, EXCEL_UPLOAD 등
- **SystemLogMenuTypeCode**: 위 메뉴 코드(00~19) 및 name/nameEn
- **MeasureLevelCode**: IL0~IL4 (getGateLevelName 등)
- **ComApprovalTypeCode**: LEVEL_UP, DROP, PERMISSION_TRANSFER(권한 이관)
- **ApprovalRequestTypeCode**: DROP, LEVEL_UP, AUTHORITY_CHANGE (공통 상세용)
- **SettingDetailCode**, **LookupTableDetailCode** 등 메뉴 전용 상세 enum은 해당 패키지 참고
