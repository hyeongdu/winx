package com.lge.winx.biz.measure.massupload.application.constants;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Mass Upload 검증 실패 시 에러 코드 (notApplied.errorCode 등).
 */
@Getter
@RequiredArgsConstructor
public enum MassUploadErrorCode {

    MEASURE_ID_DUPLICATE_IN_SHEET("MEASURE_ID_DUPLICATE_IN_SHEET", "Measure ID가 시트 내 중복됩니다.", "Measure ID를 고유하게 입력하거나 한 건만 남기세요."),
    MAPPING_CODE_DUPLICATE_IN_SHEET("MAPPING_CODE_DUPLICATE_IN_SHEET", "Mapping Code가 시트 내 중복됩니다.", "Mapping Code를 고유하게 입력하거나 한 건만 남기세요."),
    TASK_TRACKING_ID_DUPLICATE_IN_SHEET("TASK_TRACKING_ID_DUPLICATE_IN_SHEET", "동일 Measure 내 Task trackingId가 중복됩니다.", "Task trackingId를 고유하게 입력하세요."),
    /** Task 시트 오류로 동일 키의 Measure 행도 적용 제외 */
    MEASURE_ROW_NOT_APPLIED_DUE_TO_TASK_SHEET("MEASURE_ROW_NOT_APPLIED_DUE_TO_TASK_SHEET", "Task 시트 검증 오류로 해당 Measure 행은 적용되지 않습니다.", "동일 Measure의 Task 시트 오류(예: trackingId 중복)를 수정한 뒤 다시 업로드하세요."),
    /** Potential 시트 오류로 동일 키의 Measure 행도 적용 제외 */
    MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET("MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET", "Potential 시트 검증 오류로 해당 Measure 행은 적용되지 않습니다.", "동일 Measure의 Potential 시트 오류(예: Account2 중복, 연도 범위)를 수정한 뒤 다시 업로드하세요."),
    POTENTIAL_NO_REQUIRED("POTENTIAL_NO_REQUIRED", "Potential No가 비어 있습니다.", "No 값을 입력하세요."),
    POTENTIAL_NO_DUPLICATE_IN_SHEET("POTENTIAL_NO_DUPLICATE_IN_SHEET", "동일 Measure 내 Potential No가 중복됩니다.", "No를 고유하게 입력하세요."),
    POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD("POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD", "Potential 연도가 Measure 기간 밖입니다.", "Measure Start Year ~ End Year 범위 내 연도만 입력하세요."),
    MEASURE_ID_NOT_FOUND("MEASURE_ID_NOT_FOUND", "Measure ID를 찾을 수 없습니다.", "존재하는 Measure ID를 입력하거나 신규는 Mapping Code만 사용하세요."),
    MEASURE_ID_BUSINESS_MISMATCH("MEASURE_ID_BUSINESS_MISMATCH", "Measure ID가 해당 사업 소속이 아닙니다.", "해당 사업의 Measure ID를 입력하세요."),
    MAPPING_CODE_REQUIRED_FOR_NEW_ROW("MAPPING_CODE_REQUIRED_FOR_NEW_ROW", "신규 행에는 Mapping Code가 필수입니다.", "Mapping Code를 입력하세요."),
    MEASURE_NOT_RESOLVED("MEASURE_NOT_RESOLVED", "Measure ID/Mapping Code에 해당하는 Measure 행이 없습니다.", "Measure Upload 시트에 해당 키의 행을 추가하세요."),
    OH_ACCOUNT_INVALID("OH_ACCOUNT_INVALID", "OH Account 값이 lookup에 없거나 허용 목록이 아닙니다.", "OH Account는 account level 2 중 AC0052를 제외한 값만 사용 가능합니다. lookup 값을 확인하세요."),
    MODULE_NOT_FOUND("MODULE_NOT_FOUND", "입력한 Module 이름에 해당하는 모듈이 없습니다.", "해당 사업의 Module 이름을 확인하거나, 모듈을 먼저 등록하세요."),
    MODULE_STAFFING_INCOMPLETE("MODULE_STAFFING_INCOMPLETE", "해당 Module의 staffing이 모두 지정되지 않았습니다.", "Module의 PMO, Module Leader, Module Controller, Board Coach를 모두 지정하세요."),
    MODULE_STAFFING_NOT_ELIGIBLE("MODULE_STAFFING_NOT_ELIGIBLE", "해당 Module의 staffing 중 배정 불가 사용자가 포함되어 있습니다.", "Module의 PMO, Module Leader, Module Controller, Board Coach가 해당 사업 역할 후보인지 확인하세요."),
    FILE_EMPTY_OR_INVALID("FILE_EMPTY_OR_INVALID", "파일이 비어 있거나 형식이 올바르지 않습니다.", "xlsx 파일을 확인하세요."),
    NO_DATA("NO_DATA", "1~3번 시트에 데이터 행이 없습니다.", "각 시트에 1행은 헤더, 2행부터 데이터를 넣으세요. (빈 시트/헤더만 있으면 이 오류 발생)"),
    SHEET_COUNT("SHEET_COUNT", "시트 수 부족.", "최소 3개 시트가 필요합니다. 1번=Measure, 2번=Task, 3번=Potential 순서로 두세요."),
    /** Measure ID 있는 행: DB 레벨보다 낮은 레벨로 변경 불가 (레거시; 신규 검증은 MEASURE_LEVEL_CHANGE_NOT_ALLOWED 사용) */
    MEASURE_LEVEL_DOWN_NOT_ALLOWED("MEASURE_LEVEL_DOWN_NOT_ALLOWED", "Measure 레벨을 하향할 수 없습니다.", "현재 레벨보다 낮은 레벨로 변경할 수 없습니다."),
    /** Measure Upload 시트: Implementation Level 셀 미입력 */
    MEASURE_LEVEL_REQUIRED("MEASURE_LEVEL_REQUIRED", "Implementation Level은 필수입니다.", "Measure Upload 시트에 IL0, IL1, IL2(또는 00, 01, 02)를 입력하세요."),
    /** Measure Upload 시트: Implementation Level 문자열을 레벨로 인식할 수 없음 */
    MEASURE_LEVEL_INVALID("MEASURE_LEVEL_INVALID", "Implementation Level 값을 인식할 수 없습니다.", "IL0, IL1, IL2 또는 00, 01, 02 형식으로 입력하세요."),
    /** Measure ID 있는 행: 시트 Implementation Level이 DB와 다름 (상하향 모두 불가) */
    MEASURE_LEVEL_CHANGE_NOT_ALLOWED("MEASURE_LEVEL_CHANGE_NOT_ALLOWED", "Mass Upload에서는 Measure 레벨을 변경할 수 없습니다.", "DB와 동일한 Implementation Level만 입력하세요. 레벨 변경은 승인 플로우를 이용하세요."),
    /** 신규 행 또는 IL2+ 필수 필드: 해당 레벨 필수값 미충족 */
    MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING("MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING", "요청한 레벨에 필요한 필수 데이터가 없습니다.", "해당 레벨(IL1/IL2 등)에 필요한 필드를 모두 입력하세요."),
    /** 신규 IL2 행: Task Upload 시트에 해당 매핑코드의 Task 행 없음 */
    MEASURE_IL2_TASK_ROW_REQUIRED("MEASURE_IL2_TASK_ROW_REQUIRED", "IL2 신규 등록 시 Task Upload 시트에 Task 행이 필요합니다.", "Task Upload 시트에 해당 Mapping Code의 Task 행을 1개 이상 입력하세요."),
    /** 신규 IL2 행: Potential Upload 시트에 해당 매핑코드의 Potential 행 없음 */
    MEASURE_IL2_POTENTIAL_ROW_REQUIRED("MEASURE_IL2_POTENTIAL_ROW_REQUIRED", "IL2 신규 등록 시 Potential Upload 시트에 Potential 행이 필요합니다.", "Potential Upload 시트에 해당 Mapping Code의 Potential 행을 1개 이상 입력하세요."),
    /** IL1 단계에서는 Task/Potential 시트에 Act/FC 데이터 입력 불가 */
    MEASURE_IL1_ACT_FC_NOT_ALLOWED("MEASURE_IL1_ACT_FC_NOT_ALLOWED", "IL1 단계에서는 Potential에 Plan 외(Act/FC) 데이터를 입력할 수 없습니다.", "Potential은 Plan 컬럼만 사용하세요. Task 규칙은 Task Upload 필수·금지 컬럼(문서 §3.8.2)을 확인하세요."),
    /** IL1 Task: Act/FC 날짜 또는 Issues & Remarks 입력 불가(Plan만 허용) */
    TASK_IL1_PLAN_ONLY_VIOLATION("TASK_IL1_PLAN_ONLY_VIOLATION", "IL1에서는 Task에 Start/End date (Act/FC) 또는 Issues & Remarks를 입력할 수 없습니다.", "Plan 관련 컬럼만 입력하세요. Act/FC·Issues & Remarks는 IL2에서 허용됩니다."),
    /** IL1 Task: 필수 컬럼 누락 */
    TASK_IL1_REQUIRED_FIELD_MISSING("TASK_IL1_REQUIRED_FIELD_MISSING", "IL1 Task 행에 필수 값이 비어 있습니다.", "No., Action Plan, Start date (Plan), End date (Plan)를 모두 입력하세요."),
    /** IL2 Task: Issues & Remarks 제외 필수 컬럼 누락 */
    TASK_IL2_REQUIRED_FIELD_MISSING("TASK_IL2_REQUIRED_FIELD_MISSING", "IL2 Task 행에 필수 값이 비어 있습니다.", "No., Action Plan, Plan·Act/FC 날짜, Task Status를 모두 입력하세요. Issues & Remarks는 선택입니다."),
    /** Task: Plan 또는 Act/FC 날짜 순서 오류 (종료일 < 시작일) */
    TASK_DATE_ORDER_INVALID("TASK_DATE_ORDER_INVALID", "Task 날짜 순서가 잘못되었습니다. 종료일이 시작일보다 이전입니다.", "Plan 또는 Act/FC의 종료일이 시작일 이후가 되도록 수정하세요."),
    /** Mass Upload에서는 IL3, IL4 입력·수정 불가 (시트에 IL3/IL4 입력 불가, DB가 IL3/IL4인 Measure 수정 불가) */
    MEASURE_LEVEL_IL3_IL4_NOT_ALLOWED("MEASURE_LEVEL_IL3_IL4_NOT_ALLOWED", "IL3, IL4는 Mass Upload에서 입력·수정할 수 없습니다.", "Implementation Level은 IL0, IL1, IL2만 입력 가능합니다. DB가 이미 IL3/IL4인 Measure는 수정할 수 없습니다."),
    /** Measure Upload 시트: Status 셀 미입력(IL0·IL1·IL2 공통) */
    MEASURE_STATUS_REQUIRED("MEASURE_STATUS_REQUIRED", "Status는 필수입니다.", "Status를 입력하세요."),
    /** IL0 단계에서는 시트의 Status가 Not Started만 허용 */
    MEASURE_IL0_STATUS_MUST_BE_NOT_STARTED("MEASURE_IL0_STATUS_MUST_BE_NOT_STARTED", "IL0 단계에서는 Status가 Not Started만 허용됩니다.", "Status를 Not Started로 입력하세요."),
    /**
     * @deprecated IL1·IL2 빈 칸은 {@link #MEASURE_STATUS_REQUIRED} 사용. 호환용으로 유지.
     */
    @Deprecated
    MEASURE_IL1_IL2_STATUS_REQUIRED("MEASURE_IL1_IL2_STATUS_REQUIRED", "IL1·IL2 단계에서는 Status가 필수입니다.", "Status에 Started 또는 Dropped를 입력하세요."),
    /** IL1·IL2 단계에서는 시트의 Status가 Started 또는 Dropped만 허용(Not Started·Completed 등 불가) */
    MEASURE_IL1_STATUS_MUST_BE_STARTED_OR_DROPPED("MEASURE_IL1_STATUS_MUST_BE_STARTED_OR_DROPPED", "IL1·IL2 단계에서는 Status가 Started 또는 Dropped만 허용됩니다.", "Not Started 등 허용되지 않은 값은 사용할 수 없습니다. Started 또는 Dropped로 입력하세요."),
    /** IL0 단계에서는 Measure Name이 필수 */
    MEASURE_NAME_REQUIRED_IL0("MEASURE_NAME_REQUIRED_IL0", "IL0 단계에서는 Measure Name이 필수입니다.", "Measure Name을 입력하세요."),
    /** IL0 단계에서는 §3.5 `×` 컬럼(Frequency, OH Account, Customized, Assumption, Measure Description)에 값을 넣을 수 없음 */
    MEASURE_IL0_FORBIDDEN_COLUMN_NOT_EMPTY("MEASURE_IL0_FORBIDDEN_COLUMN_NOT_EMPTY", "IL0 단계에서는 해당 컬럼에 값을 입력할 수 없습니다.", "Frequency, OH Account, Customized, Assumption, Measure Description는 비워 두세요."),
    /** IL0 단계에서는 Task Upload 시트에 데이터 행이 있으면 안 됨 */
    MEASURE_IL0_TASK_SHEET_NOT_ALLOWED("MEASURE_IL0_TASK_SHEET_NOT_ALLOWED", "IL0 단계에서는 Task Upload 시트에 행을 입력할 수 없습니다.", "Task 시트에서 해당 Measure 행을 제거하세요."),
    /** IL0 단계에서는 Potential Upload 시트에 데이터 행이 있으면 안 됨 */
    MEASURE_IL0_POTENTIAL_SHEET_NOT_ALLOWED("MEASURE_IL0_POTENTIAL_SHEET_NOT_ALLOWED", "IL0 단계에서는 Potential Upload 시트에 행을 입력할 수 없습니다.", "Potential 시트에서 해당 Measure 행을 제거하세요."),
    /** IL0 단계에서 Task·Potential 중 하나라도 행이 있으면 Measure 행도 적용 제외(요약) */
    MEASURE_IL0_SUBSHEETS_NOT_ALLOWED("MEASURE_IL0_SUBSHEETS_NOT_ALLOWED", "IL0 단계에서는 Task·Potential 시트에 행을 둘 수 없습니다.", "Task·Potential 시트에서 해당 Measure 관련 행을 모두 제거하세요."),
    /** §3.5 표 기준 Measure Upload 필수(`필`) 컬럼 누락 */
    MEASURE_REQUIRED_FIELD_MISSING("MEASURE_REQUIRED_FIELD_MISSING", "Measure Upload 필수 필드가 비어 있습니다.", "문서 §3.5 표의 해당 레벨 필수 컬럼을 모두 입력하세요."),
    /** Measure Upload: Department 값이 department 테이블에 없음 */
    DEPARTMENT_INVALID("DEPARTMENT_INVALID", "Department 값이 유효하지 않습니다.", "등록된 Department 이름 또는 영문명을 입력하세요."),
    /** Measure Upload: Measure Type 값이 lookup에 없음 */
    MEASURE_TYPE_INVALID("MEASURE_TYPE_INVALID", "Measure Type 값이 유효하지 않습니다.", "Measure Type에 등록된 값을 입력하세요."),
    /** Measure Upload: Legal Entity 값이 DB 목록에 없음 */
    LEGAL_ENTITY_INVALID("LEGAL_ENTITY_INVALID", "Legal Entity 값이 유효하지 않습니다.", "Legal Entity에 등록된 값을 입력하세요."),
    /** Measure Upload: Frequency 값이 lookup에 없음 */
    FREQUENCY_INVALID("FREQUENCY_INVALID", "Frequency 값이 유효하지 않습니다.", "Frequency에 등록된 값을 입력하세요."),
    /** Measure Upload: Customized 값이 lookup에 없음 */
    CUSTOMIZED_INVALID("CUSTOMIZED_INVALID", "Customized 값이 유효하지 않습니다.", "Customized에 등록된 값을 입력하세요."),
    /** @deprecated Currency는 Potential 시트에만 둠 — {@link #POTENTIAL_CURRENCY_INCONSISTENT_IN_GROUP} 등 사용 */
    @Deprecated
    MEASURE_CURRENCY_MISMATCH_BETWEEN_SHEETS("MEASURE_CURRENCY_MISMATCH_BETWEEN_SHEETS", "Measure Upload와 Potential Upload의 통화(Currency)가 일치하지 않습니다.", "Potential 시트 그룹 내 통화를 통일하거나, 기존 Measure와 맞춰 주세요."),
    /**
     * 기존 Measure의 DB 통화와 Potential 시트 통화 불일치.
     * 기존 Measure(IL1/IL2)는 통화 변경을 허용하지 않는다.
     */
    MEASURE_CURRENCY_MISMATCH_WITH_DB("MEASURE_CURRENCY_MISMATCH_WITH_DB", "DB에 저장된 Measure 통화와 Potential 시트의 통화가 일치하지 않습니다.", "기존 Measure(IL1/IL2)의 통화 변경은 허용되지 않습니다. DB 통화와 동일하게 입력하세요."),
    /** Potential 행에 Currency가 비어 있음 */
    POTENTIAL_CURRENCY_REQUIRED("POTENTIAL_CURRENCY_REQUIRED", "Potential Upload 행에 Currency가 필요합니다.", "해당 행에 Currency를 입력하세요."),
    /** Potential Currency 셀 값을 통화 코드로 해석할 수 없음 */
    POTENTIAL_CURRENCY_INVALID("POTENTIAL_CURRENCY_INVALID", "Potential Upload의 Currency 값이 유효하지 않습니다.", "KRW, USD 등 지원 통화 형식으로 입력하세요."),
    /** 같은 Measure 그룹 키 안에서 Potential Currency가 행마다 다름 */
    POTENTIAL_CURRENCY_INCONSISTENT_IN_GROUP("POTENTIAL_CURRENCY_INCONSISTENT_IN_GROUP", "같은 Measure에 대해 Potential 시트의 Currency가 서로 다릅니다.", "해당 Measure의 모든 Potential 행에 동일한 Currency를 입력하세요."),
    /** Potential: 같은 Measure 내 Account2 텍스트 중복 */
    POTENTIAL_ACCOUNT2_DUPLICATE_IN_SHEET("POTENTIAL_ACCOUNT2_DUPLICATE_IN_SHEET", "같은 Measure 내 Account2 텍스트가 중복됩니다.", "같은 Measure 내에서는 Account2 텍스트를 고유하게 입력하거나, 중복 행을 제거하세요."),
    /** Potential: 기존 DB Potential과 같은 Account2 의미 중복 */
    POTENTIAL_ACCOUNT2_DUPLICATE_WITH_DB("POTENTIAL_ACCOUNT2_DUPLICATE_WITH_DB", "해당 Measure에 같은 Account2 의미의 Potential이 이미 존재합니다.", "기존 Potential을 수정/삭제하거나, Account2를 변경한 뒤 다시 업로드하세요."),
    /** 신규 Measure: 같은 이니셔티브에 동일 이름의 Measure가 이미 DB에 존재 */
    MEASURE_NAME_DUPLICATE_WITH_DB("MEASURE_NAME_DUPLICATE_WITH_DB", "같은 이니셔티브에 동일 이름의 Measure가 이미 존재합니다.", "Measure Name을 다른 이름으로 변경하거나 기존 Measure를 수정하세요."),
    /** 신규 Measure: 시트 내에서 같은 이니셔티브에 동일 이름이 중복 */
    MEASURE_NAME_DUPLICATE_IN_SHEET("MEASURE_NAME_DUPLICATE_IN_SHEET", "시트 내에서 같은 이니셔티브에 동일 Measure Name이 중복됩니다.", "Measure Name을 고유하게 입력하거나 중복 행을 제거하세요."),
    /**
     * 기등록 Measure: 시트의 Module~Initiative 경로가 DB에 없거나(신규 노드 생성으로 이어질 수 있음),
     * DB상 현재 소속 Initiative와 다름 — Mass Upload에서는 노드 트리 이동 불가.
     */
    EXISTING_MEASURE_NODE_TREE_PATH_MISMATCH("EXISTING_MEASURE_NODE_TREE_PATH_MISMATCH",
            "기등록 Measure는 Mass Upload에서 노드 트리(Module~Initiative) 이동이 허용되지 않습니다.",
            "시트의 Module, Workstream, Project, Initiative가 Measure의 현재 소속과 일치하도록 입력하세요. 트리 이동은 승인·화면 플로우를 이용하세요."),
    /** 검증 이후 적용(DB 반영) 단계에서 예기치 않은 오류 (메시지는 응답에 별도 기재) */
    APPLY_UNEXPECTED("APPLY_UNEXPECTED", "적용 단계에서 오류가 발생했습니다.", "로그를 확인하거나 담당자에게 문의하세요."),
    ;

    private final String code;
    private final String defaultMessage;
    private final String actionHint;
}
