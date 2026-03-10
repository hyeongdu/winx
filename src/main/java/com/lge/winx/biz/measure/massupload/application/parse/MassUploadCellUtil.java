package com.lge.winx.biz.measure.massupload.application.parse;

import java.util.Map;

/**
 * Mass Upload 엑셀 셀 조회 유틸.
 * <p>헤더 이름으로 셀 값을 찾을 때 trim + 대소문자 무시로 매칭한다.</p>
 *
 * <h3>코드에서 기대하는 시트별 헤더 (매칭 시 trim·대소문자 무시)</h3>
 * <ul>
 *   <li><b>Measure Upload</b>: "Measure ID", "Mapping Code", "Measure Name", "Start Year", "End Year",
 *       "Measure Type", "Legal Entity", "Cost Center", "Measure Owner", "Currency", "Description"</li>
 *   <li><b>Task Upload</b>: "Measure ID", "Mapping Code", "Task trackingId", "Action", "Remarks",
 *       "Task Status", "Plan Start", "Plan End", "Start", "End", "Description"</li>
 *   <li><b>Potential Upload</b>: "Measure ID", "Mapping Code", "No", "Account2", 그리고 연도 컬럼("2024", "2025" 등)</li>
 * </ul>
 * <p>시트명은 정확히 "Measure Upload", "Task Upload", "Potential Upload" (대소문자·공백 일치).</p>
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
