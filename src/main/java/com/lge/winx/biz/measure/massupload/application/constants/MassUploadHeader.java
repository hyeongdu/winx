package com.lge.winx.biz.measure.massupload.application.constants;

/**
 * Mass Upload 엑셀 시트별 헤더(컬럼명) 상수.
 * <p>파서는 엑셀 5행 헤더 문자열을 그대로 키로 쓰며, 이후 단계에서 이 상수로 셀 값을 조회한다.</p>
 * <p>Potential 시트는 연도/월 컬럼(202601, 202602 등)이 동적이므로 고정 컬럼만 정의한다.</p>
 */
public final class MassUploadHeader {

    private MassUploadHeader() {
    }

    // ---------- 공통 (Measure / Task / Potential 시트 모두 사용) ----------
    /** Measure ID (tracking_id) */
    public static final String MEASURE_ID = "Measure ID";
    /** Mapping Code (신규 행 식별용) */
    public static final String MAPPING_CODE = "Mapping Code";

    // ---------- Measure Upload 시트 ----------
    /** Measure Name */
    public static final String MEASURE_NAME = "Measure Name";
    /** Start Year */
    public static final String START_YEAR = "Start Year";
    /** End Year */
    public static final String END_YEAR = "End Year";
    /** Measure Type */
    public static final String MEASURE_TYPE = "Measure Type";
    /** Legal Entity */
    public static final String LEGAL_ENTITY = "Legal Entity";
    /** Department (Measure Upload 시트 고정 헤더) */
    public static final String DEPARTMENT = "Department";
    /** Measure Owner */
    public static final String MEASURE_OWNER = "Measure Owner";
    /** Currency */
    public static final String CURRENCY = "Currency";
    /** Measure Description */
    public static final String DESCRIPTION = "Measure Description";
    /** Assumption */
    public static final String ASSUMPTION = "Assumption";
    /** OH Account (account level 2, AC0052 제외) */
    public static final String OH_ACCOUNT = "OH Account";
    /** Frequency (Recurring 등) */
    public static final String FREQUENCY = "Frequency";
    /** Customized (Not applicable 등) */
    public static final String CUSTOMIZED = "Customized";
    /** Module (이름으로 존재·staffing 검증용) */
    public static final String MODULE = "Module";
    /** Workstream */
    public static final String WORKSTREAM = "Workstream";
    /** Project */
    public static final String PROJECT = "Project";
    /** Initiative */
    public static final String INITIATIVE = "Initiative";
    /** Implementation Level (엑셀 헤더명. 기존 Measure일 때 시트 값이 DB 레벨보다 낮으면 notApplied) */
    public static final String MEASURE_LEVEL = "Implementation Level";
    /** Status (Measure 상태. IL0: Not Started만 또는 빈 칸, IL1·IL2: Started·Dropped 필수) */
    public static final String MEASURE_STATUS = "Status";

    // ---------- Task Upload 시트 ----------
    /** Task trackingId (엑셀 헤더: No.) */
    public static final String TASK_TRACKING_ID = "No.";
    /** Action (엑셀 헤더: Action Plan) */
    public static final String ACTION = "Action Plan";
    /** Remarks (엑셀 헤더: Issues & Remarks) */
    public static final String REMARKS = "Issues & Remarks";
    /** Task Status */
    public static final String TASK_STATUS = "Task Status";
    /** Plan Start (엑셀 헤더: Start date (Plan)) */
    public static final String PLAN_START = "Start date\n(Plan)";
    /** Plan End (엑셀 헤더: End date (Plan)) */
    public static final String PLAN_END = "End date\n(Plan)";
    /** Start (엑셀 헤더: Start date (Act/FC)) */
    public static final String START = "Start date\n(Act/FC)";
    /** End (엑셀 헤더: End date (Act/FC)) */
    public static final String END = "End date\n(Act/FC)";

    // ---------- Potential Upload 시트 (고정 컬럼만, 연도/월 컬럼은 동적) ----------
    /** Account(Large) — Others(KPIs) 인 경우 Account(Medium) 은 코드가 아닌 name 텍스트로 처리 */
    public static final String ACCOUNT_LARGE = "Account(Large)";
    /** Account(Medium) — 코드(일반) 또는 Others(KPIs) 시 name 텍스트(식별) */
    public static final String ACCOUNT2 = "Account(Medium)";
}
