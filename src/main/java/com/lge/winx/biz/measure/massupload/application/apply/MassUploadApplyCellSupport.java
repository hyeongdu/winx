package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.common.enums.MeasureLevelCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

/**
 * Mass Upload Apply 단계에서 행·셀 파싱 유틸 (static).
 */
public final class MassUploadApplyCellSupport {

    private MassUploadApplyCellSupport() {
    }

    /** Implementation Level 셀 파싱. 검증 단계와 동일(00/01 또는 IL0/IL1 등). */
    public static MeasureLevelCode parseMeasureLevelCell(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.trim();
        try {
            return MeasureLevelCode.fromCode(v);
        } catch (Exception e) {
            try {
                return MeasureLevelCode.valueOf(v);
            } catch (Exception e2) {
                return null;
            }
        }
    }

    public static String resolveCodeFromMap(String cellValue, Map<String, String> nameEnToCode) {
        if (cellValue == null || cellValue.isBlank() || nameEnToCode == null) {
            return null;
        }
        return nameEnToCode.get(cellValue.trim().toLowerCase());
    }

    public static String resolveDepartmentCode(String cellValue, ApplyContext ctx) {
        if (cellValue == null || cellValue.isBlank() || ctx == null) {
            return null;
        }
        return resolveCodeFromMap(cellValue, ctx.getDepartmentNameEnToCode());
    }

    public static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    public static String cellDepartment(MeasureUploadRowDto row) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeader(row.getCells(), MassUploadHeader.DEPARTMENT);
    }

    public static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    public static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    public static Integer parseYear(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim();
        if (v.length() >= 4 && (v.charAt(0) == 'Y' || v.charAt(0) == 'y')) {
            v = v.substring(1).trim();
        }
        if (v.length() != 4) {
            return null;
        }
        try {
            int y = Integer.parseInt(v);
            return (y >= 1900 && y <= 2100) ? y : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Integer parseInteger(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Long parseLong(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static LocalDate parseLocalDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static BigDecimal parseBigDecimal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Potential 행에서 해당 연도 금액 계산.
     *
     * @param planOnly true면 "(Plan)" 포함 컬럼만 합산 (IL1 시 Act/FC 제외)
     */
    public static BigDecimal sumYearAmountFromCells(Map<String, String> cells, int year, boolean planOnly) {
        if (cells == null || cells.isEmpty()) {
            return null;
        }
        String yearStr = String.valueOf(year);
        String direct = MassUploadCellUtil.getCellValueByHeader(cells, yearStr);
        if (direct != null && !direct.isBlank()) {
            BigDecimal v = parseBigDecimal(direct);
            return v != null ? v : BigDecimal.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (planOnly && !key.toLowerCase().contains("(plan)")) {
                continue;
            }
            if (key.length() >= 6 && key.substring(0, 6).matches("\\d{6}")) {
                int y = Integer.parseInt(key.substring(0, 4));
                if (y == year) {
                    BigDecimal v = parseBigDecimal(e.getValue());
                    if (v != null) {
                        sum = sum.add(v);
                    }
                }
            }
        }
        return sum;
    }

    /** OH Account 셀 값 → code (코드 그대로이거나 name_en → code). */
    public static String resolveOhAccountCode(String cellValue, Set<String> ohAccountValidCodes, Map<String, String> ohAccountNameEnToCode) {
        if (cellValue == null || cellValue.isBlank()) {
            return null;
        }
        String trimmed = cellValue.trim();
        if (ohAccountValidCodes != null && ohAccountValidCodes.contains(trimmed)) {
            return trimmed;
        }
        return ohAccountNameEnToCode != null ? ohAccountNameEnToCode.get(trimmed.toLowerCase()) : null;
    }
}
