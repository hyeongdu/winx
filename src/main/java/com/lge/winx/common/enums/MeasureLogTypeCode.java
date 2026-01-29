package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 통합 로그 유형 코드 (com_code.group_code = 'measure_log_type_code')
 */
@Getter
@RequiredArgsConstructor
public enum MeasureLogTypeCode {
    
    MEASURE_CREATE("measure_log_type_code", "01", "메저 등록"),
    MEASURE_UPDATE_INFO("measure_log_type_code", "02", "메저 정보수정"),
    MEASURE_UPDATE_STAFFING("measure_log_type_code", "03", "메저 Staffing수정"),
    MEASURE_REQUEST_LEVEL_UP("measure_log_type_code", "04", "메저 레벨상향요청"),
    MEASURE_CHANGE_STATUS("measure_log_type_code", "05", "메저 상태변경"),
    MEASURE_DELETE("measure_log_type_code", "06", "메저 삭제"),
    TASK_CREATE("measure_log_type_code", "11", "태스크 등록"),
    TASK_UPDATE("measure_log_type_code", "12", "태스크 수정"),
    TASK_DELETE("measure_log_type_code", "13", "태스크 삭제"),
    POTENTIAL_CREATE("measure_log_type_code", "21", "Potential 등록"),
    POTENTIAL_UPDATE("measure_log_type_code", "22", "Potential 수정"),
    POTENTIAL_DELETE("measure_log_type_code", "23", "Potential 삭제"),
    LEVEL_UP_REQUEST("measure_log_type_code", "31", "레벨상향 승인 요청"),
    LEVEL_UP_APPROVED("measure_log_type_code", "32", "레벨상향 승인"),
    LEVEL_UP_RE_REVIEW("measure_log_type_code", "33", "레벨상향 승인재검토"),
    LEVEL_UP_APPROVED_CANCELLED("measure_log_type_code", "34", "레벨상향 승인 취소"),
    LEVEL_UP_REQUEST_CANCELLED("measure_log_type_code", "35", "레벨상향 승인 요청 취소"),
    SUBMISSION_COMPLETED("measure_log_type_code", "41", "제출완료"),
    DROP_REQUEST("measure_log_type_code", "51", "드랍 승인 요청"),
    DROP_APPROVED("measure_log_type_code", "52", "드랍 승인"),
    DROP_RE_REVIEW("measure_log_type_code", "53", "드랍 승인재검토"),
    DROP_REQUEST_CANCELLED("measure_log_type_code", "54", "드랍 승인 요청 취소"),
    TRANSFER_REQUEST("measure_log_type_code", "61", "권한이관 승인 요청"),
    TRANSFER_APPROVED("measure_log_type_code", "62", "권한이관 승인"),
    TRANSFER_RE_REVIEW("measure_log_type_code", "63", "권한이관 승인재검토"),
    TRANSFER_REQUEST_CANCELLED("measure_log_type_code", "64", "권한이관 승인 요청 취소"),
    ;

    private final String groupCode;
    private final String code;
    private final String name;

    public static MeasureLogTypeCode fromCode(String code) {
        for (MeasureLogTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown measure_log_type_code: " + code);
    }
}
