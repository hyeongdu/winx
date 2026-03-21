package com.lge.winx.biz.measure.massupload.application.constants;

/**
 * Mass Upload 공통 상수 (파일명, fallback 등).
 */
public final class MassUploadConstants {

    private MassUploadConstants() {
    }

    /** 기본 파일명 (원본명 없을 때) */
    public static final String DEFAULT_FILE_NAME = "upload.xlsx";

    /** 기본 등록자 ID (컨텍스트 없을 때) */
    public static final String DEFAULT_REG_ID = "mass-upload";

    /** 파일명에 사용할 수 없는 콜론 대체 문자 */
    public static final String COLON_REPLACEMENT = "-";

    /** 파일명 접미어 구분자 (원본명_시각) */
    public static final String FILE_NAME_SEPARATOR = "_";

    /** 응답 JSON 직렬화 실패 시 fallback */
    public static final String FALLBACK_JSON = "{}";

    /**
     * DB 반영(Apply) 단계에서 노드 Measure 관련 예외가 났을 때,
     * {@code notApplied.items[].message}에 출처를 알리기 위해 붙이는 접두어.
     */
    public static final String NODE_MEASURE_APPLY_MESSAGE_PREFIX = "노드 Measure 적용: ";
}
