package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메저 변경 유형 코드 (com_code.group_code = 'measure_change_type')
 */
@Getter
@RequiredArgsConstructor
public enum ComMeasureChangeTypeCode {

    CREATE("01", "등록"),
    UPDATE_INFO("02", "정보수정"),
    UPDATE_STAFFING("03", "Staffing수정"),
    CHANGE_LEVEL_STATUS("04", "레벨상태변경"),
    CHANGE_STATUS("05", "상태변경"),
    DELETE("06", "삭제"),
    CREATE_PLAN("07", "Plan 등록"),
    RESTORE("08", "복구"),
    MOVE_NODE("09", "노드 이동"),
    ;

    private final String code;
    private final String name;

    public static ComMeasureChangeTypeCode fromCode(String code) {
        for (ComMeasureChangeTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown measure_change_type: " + code);
    }
}
