package com.lge.winx.biz.measure.massupload.application.parse;

import java.util.Map;

/**
 * Mass Upload 엑셀 셀 조회 유틸.
 * <p>헤더 이름으로 셀 값을 찾을 때 trim + 대소문자 무시로 매칭한다.</p>
 *
 * <p>고정 헤더 키는 {@link com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader}에서
 * 관리한다. Measure/Task 시트는 해당 상수 사용, Potential 시트는 고정 컬럼(Measure ID, Mapping Code, No, Account2)만
 * 상수이며 연도/월 컬럼(202601, 202602 등)은 동적이라 문자열로 조회한다.</p>
 */
public final class MassUploadCellUtil {

    private MassUploadCellUtil() {
    }

    /**
     * 헤더 이름으로 셀 값 조회. Map의 키(헤더)를 trim 후 대소문자 무시로 비교한다.
     *
     * @param cells      행의 컬럼명 → 셀값 Map (파서가 1행=헤더 기준으로 채움)
     * @param headerName 찾을 헤더 이름 (예: "Measure ID", "Mapping Code")
     * @return 해당 헤더의 셀 값, 없으면 null
     */
    public static String getCellValueByHeader(Map<String, String> cells, String headerName) {
        if (cells == null || headerName == null) {
            return null;
        }
        String normalized = headerName.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        String lower = normalized.toLowerCase();
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey();
            if (key != null && key.trim().toLowerCase().equals(lower)) {
                return e.getValue();
            }
        }
        return null;
    }
}
