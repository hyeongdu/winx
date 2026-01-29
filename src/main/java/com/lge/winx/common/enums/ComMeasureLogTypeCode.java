package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 통합 로그 유형 코드 (com_code.group_code = 'measure_log_type_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComMeasureLogTypeCode {

    MEASURE_CREATE("01", "메저 등록"),
    MEASURE_UPDATE_INFO("02", "메저 정보수정"),
    MEASURE_UPDATE_STAFFING("03", "메저 Staffing수정"),
    MEASURE_REQUEST_LEVEL_UP("04", "메저 레벨상향요청"),
    MEASURE_CHANGE_STATUS("05", "메저 상태변경"),
    MEASURE_DELETE("06", "메저 삭제"),
    TASK_CREATE("11", "태스크 등록"),
    TASK_UPDATE("12", "태스크 수정"),
    TASK_DELETE("13", "태스크 삭제"),
    POTENTIAL_CREATE("21", "Potential 등록"),
    POTENTIAL_UPDATE("22", "Potential 수정"),
    POTENTIAL_DELETE("23", "Potential 삭제"),
    LEVEL_UP_REQUEST("31", "레벨상향 승인 요청"),
    LEVEL_UP_APPROVED("32", "레벨상향 승인"),
    LEVEL_UP_RE_REVIEW("33", "레벨상향 승인재검토"),
    LEVEL_UP_APPROVED_CANCELLED("34", "레벨상향 승인 취소"),
    LEVEL_UP_REQUEST_CANCELLED("35", "레벨상향 승인 요청 취소"),
    SUBMISSION_COMPLETED("41", "제출완료"),
    DROP_REQUEST("51", "드랍 승인 요청"),
    DROP_APPROVED("52", "드랍 승인"),
    DROP_RE_REVIEW("53", "드랍 승인재검토"),
    DROP_REQUEST_CANCELLED("54", "드랍 승인 요청 취소"),
    TRANSFER_REQUEST("61", "권한이관 승인 요청"),
    TRANSFER_APPROVED("62", "권한이관 승인"),
    TRANSFER_RE_REVIEW("63", "권한이관 승인재검토"),
    TRANSFER_REQUEST_CANCELLED("64", "권한이관 승인 요청 취소"),
    ;

    private final String code;
    private final String name;

    public static ComMeasureLogTypeCode fromCode(String code) {
        for (ComMeasureLogTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown measure_log_type_code: " + code);
    }
}
