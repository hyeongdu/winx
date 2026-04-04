package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

    /**
     * Task 시트 전용. 셀이 비어 있으면 null. 값이 있으면 ISO-8601({@code yyyy-MM-dd})로만 파싱하며,
     * 존재하지 않는 일자(예: 2025-11-31)나 형식 오류 시 {@link CustomApiException}({@link BaseErrorCode#INVALID_REQUEST}).
     *
     * @param fieldLabel 에러 메시지용 (예: {@code Plan 시작일})
     */
    public static LocalDate parseLocalDateStrictForTask(String s, String fieldLabel) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String trimmed = s.trim();
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    fieldLabel + ": 유효하지 않은 날짜입니다. (" + trimmed + ")");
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
     * Potential 시트 금액: 소수 셋째 자리에서 절사(0 방향)한 뒤 통화 배수(KRW 백만·USD/EUR 1,000 등)를 곱한다.
     * 엑셀 부동소수 표현·불필요한 자릿수를 잘라 단위 변환 전에 고정한다.
     */
    public static BigDecimal truncatePotentialSheetAmount(BigDecimal v) {
        if (v == null) {
            return null;
        }
        if (v.signum() >= 0) {
            return v.setScale(3, RoundingMode.DOWN);
        }
        return v.negate().setScale(3, RoundingMode.DOWN).negate();
    }

    /**
     * Potential 행에서 해당 연도 금액 계산.
     *
     * @param planOnly true면 "(Plan)" 포함 컬럼만 합산 (IL1·IL2 Plan 반영)
     */
    public static BigDecimal sumYearAmountFromCells(Map<String, String> cells, int year, boolean planOnly) {
        if (cells == null || cells.isEmpty()) {
            return null;
        }
        String yearStr = String.valueOf(year);
        String direct = MassUploadCellUtil.getCellValueByHeader(cells, yearStr);
        if (direct != null && !direct.isBlank()) {
            BigDecimal v = truncatePotentialSheetAmount(parseBigDecimal(direct));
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
                    BigDecimal v = truncatePotentialSheetAmount(parseBigDecimal(e.getValue()));
                    if (v != null) {
                        sum = sum.add(v);
                    }
                }
            }
        }
        return sum;
    }

    /**
     * 해당 연도의 {@code YYYYMM (Plan)} 셀마다 통화 배율을 곱한 값을 {@code amountJan}~{@code amountDec} 에 넣는다.
     * 월 셀이 없으면 해당 월은 null. 연도 단일 컬럼({@code 2026})만 있는 경우 월 키가 없어 모두 null일 수 있다(합계는 {@link #sumYearAmountFromCells} 로만 잡힘).
     */
    public static void applyPlanMonthAmountsScaled(
            SavePotentialExecutionItemRequest item,
            Map<String, String> cells,
            int year,
            BigDecimal multiplier) {
        if (item == null || cells == null || cells.isEmpty() || multiplier == null) {
            return;
        }
        for (int m = 1; m <= 12; m++) {
            String yyyymm = String.format("%04d%02d", year, m);
            BigDecimal raw = findMonthPlanCellRaw(cells, yyyymm);
            BigDecimal scaled = raw != null ? raw.multiply(multiplier) : null;
            setItemMonthAmount(item, m, scaled);
        }
    }

    /**
     * IL2 Implementation 패스: {@code YYYYMM} 헤더 중 "(Plan)" 이 **없는** 월(Act/FC 등)만 배율 적용해 월별 필드에 넣는다.
     */
    public static void applyExecutionMonthAmountsScaled(
            SavePotentialExecutionItemRequest item,
            Map<String, String> cells,
            int year,
            BigDecimal multiplier) {
        if (item == null || cells == null || cells.isEmpty() || multiplier == null) {
            return;
        }
        for (int m = 1; m <= 12; m++) {
            String yyyymm = String.format("%04d%02d", year, m);
            BigDecimal raw = findMonthNonPlanCellRaw(cells, yyyymm);
            BigDecimal scaled = raw != null ? raw.multiply(multiplier) : null;
            setItemMonthAmount(item, m, scaled);
        }
    }

    /** 동일 {@code YYYYMM} 접두사·(Plan) 조건인 열이 여러 개면 연간 합산과 같이 합한다. */
    private static BigDecimal findMonthPlanCellRaw(Map<String, String> cells, String yyyymm6) {
        BigDecimal sum = null;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (key.length() < 6 || !key.substring(0, 6).equals(yyyymm6)) {
                continue;
            }
            if (!key.toLowerCase().contains("(plan)")) {
                continue;
            }
            BigDecimal v = truncatePotentialSheetAmount(parseBigDecimal(e.getValue()));
            if (v != null) {
                sum = sum == null ? v : sum.add(v);
            }
        }
        return sum;
    }

    private static BigDecimal findMonthNonPlanCellRaw(Map<String, String> cells, String yyyymm6) {
        BigDecimal sum = null;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (key.length() < 6 || !key.substring(0, 6).equals(yyyymm6)) {
                continue;
            }
            if (key.toLowerCase().contains("(plan)")) {
                continue;
            }
            BigDecimal v = truncatePotentialSheetAmount(parseBigDecimal(e.getValue()));
            if (v != null) {
                sum = sum == null ? v : sum.add(v);
            }
        }
        return sum;
    }

    private static void setItemMonthAmount(SavePotentialExecutionItemRequest item, int month1to12, BigDecimal v) {
        switch (month1to12) {
            case 1 -> item.setAmountJan(v);
            case 2 -> item.setAmountFeb(v);
            case 3 -> item.setAmountMar(v);
            case 4 -> item.setAmountApr(v);
            case 5 -> item.setAmountMay(v);
            case 6 -> item.setAmountJun(v);
            case 7 -> item.setAmountJul(v);
            case 8 -> item.setAmountAug(v);
            case 9 -> item.setAmountSep(v);
            case 10 -> item.setAmountOct(v);
            case 11 -> item.setAmountNov(v);
            case 12 -> item.setAmountDec(v);
            default -> {
            }
        }
    }

    /**
     * IL2 두 번째 단계 — 연도별 {@code YYYYMM…} 헤더 중 "(Plan)" 이 없는 월만 합산.
     * 연도 단일 컬럼({@code 2026} 등)은 Plan/실행 구분이 없어 이 패스에서는 무시한다(Plan 패스에서만 사용).
     */
    public static BigDecimal sumYearAmountFromCellsExecutionOnly(Map<String, String> cells, int year) {
        if (cells == null || cells.isEmpty()) {
            return null;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (key.toLowerCase().contains("(plan)")) {
                continue;
            }
            if (key.length() >= 6 && key.substring(0, 6).matches("\\d{6}")) {
                int y = Integer.parseInt(key.substring(0, 4));
                if (y == year) {
                    BigDecimal v = truncatePotentialSheetAmount(parseBigDecimal(e.getValue()));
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
