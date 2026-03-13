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
    /** Cost Center */
    public static final String COST_CENTER = "Cost Center";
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

    // ---------- Task Upload 시트 ----------
    /** Task trackingId */
    public static final String TASK_TRACKING_ID = "Task trackingId";
    /** Action */
    public static final String ACTION = "Action";
    /** Remarks (이슈·비고 등) */
    public static final String REMARKS = "Remarks";
    /** Task Status */
    public static final String TASK_STATUS = "Task Status";
    /** Plan Start (Start date Plan) */
    public static final String PLAN_START = "Plan Start";
    /** Plan End (End date Plan) */
    public static final String PLAN_END = "Plan End";
    /** Start (Act/FC Start) */
    public static final String START = "Start";
    /** End (Act/FC End) */
    public static final String END = "End";

    // ---------- Potential Upload 시트 (고정 컬럼만, 연도/월 컬럼은 동적) ----------
    /** No (Potential tracking_id) */
    public static final String POTENTIAL_NO = "No";
    /** Account2 (Account/Medium 등) */
    public static final String ACCOUNT2 = "Account2";
}
