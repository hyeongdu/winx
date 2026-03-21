package com.lge.winx.biz.measure.potential.application.domain;

import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Potential 데이터가 Measure 정책과 맞는지 검증하는 도메인 규칙.
 * <p>
 * Mass Upload·API 등 출처와 무관하게 동일 규칙을 재사용한다.
 * </p>
 */
public final class PotentialValidator {

    private PotentialValidator() {
    }

    /**
     * Potential의 특정 연도 칸에 <b>의미 있는 값</b>이 있는데, 그 연도가 Measure 허용 구간 {@code [measureStartYear, measureEndYear]} 밖이면 정책 위반이다.
     * <p>
     * {@code null}·공백·{@code "0"} 만 있는 칸은 "미입력"으로 보고 위반으로 보지 않는다(Mass Upload 엑셀 규칙과 동일).
     * </p>
     */
    public static boolean isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
            int year,
            int measureStartYear,
            int measureEndYear,
            String cellOrFieldValue) {
        if (isBlankOrZeroLike(cellOrFieldValue)) {
            return false;
        }
        return isOutsideInclusiveYearRange(year, measureStartYear, measureEndYear);
    }

    /**
     * 문자열 대신 정수 금액·수량 등을 받을 때. {@code null} 또는 {@code 0} 은 미입력으로 본다.
     */
    public static boolean isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
            int year,
            int measureStartYear,
            int measureEndYear,
            Integer cellOrFieldAmount) {
        if (isBlankOrZeroLike(cellOrFieldAmount)) {
            return false;
        }
        return isOutsideInclusiveYearRange(year, measureStartYear, measureEndYear);
    }

    /**
     * 연도 목록과 셀 문자열 목록이 같은 순서·같은 길이일 때, 한 건이라도 위반하면 {@code true}.
     *
     * @throws IllegalArgumentException 두 리스트 길이가 다르거나 둘 중 하나가 {@code null}일 때
     */
    public static boolean anyPotentialYearOutsideMeasurePeriodWithMeaningfulParallelStringCells(
            List<Integer> years,
            List<String> cellValues,
            int measureStartYear,
            int measureEndYear) {
        requireSameSizeNonNull(years, cellValues);
        for (int i = 0; i < years.size(); i++) {
            if (isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
                    years.get(i), measureStartYear, measureEndYear, cellValues.get(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 연도 목록과 셀 정수 목록이 같은 순서·같은 길이일 때. 셀 값은 {@code null}/0 이면 미입력.
     *
     * @throws IllegalArgumentException 두 리스트 길이가 다르거나 둘 중 하나가 {@code null}일 때
     */
    public static boolean anyPotentialYearOutsideMeasurePeriodWithMeaningfulParallelIntegerCells(
            List<Integer> years,
            List<Integer> cellValues,
            int measureStartYear,
            int measureEndYear) {
        requireSameSizeNonNull(years, cellValues);
        for (int i = 0; i < years.size(); i++) {
            if (isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
                    years.get(i), measureStartYear, measureEndYear, cellValues.get(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * DTO 목록 등에서 연도·셀(문자열)을 추출해 한 건이라도 위반하면 {@code true}.
     */
    public static <T> boolean anyPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
            List<T> items,
            ToIntFunction<T> yearExtractor,
            Function<T, String> cellStringExtractor,
            int measureStartYear,
            int measureEndYear) {
        if (items == null || items.isEmpty()) {
            return false;
        }
        for (T item : items) {
            if (isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
                    yearExtractor.applyAsInt(item),
                    measureStartYear,
                    measureEndYear,
                    cellStringExtractor.apply(item))) {
                return true;
            }
        }
        return false;
    }

    /**
     * DTO 목록 등에서 연도·셀(정수, null/0=미입력)을 추출해 한 건이라도 위반하면 {@code true}.
     */
    public static <T> boolean anyPotentialYearOutsideMeasurePeriodWithMeaningfulValueUsingIntegerCells(
            List<T> items,
            ToIntFunction<T> yearExtractor,
            Function<T, Integer> cellIntegerExtractor,
            int measureStartYear,
            int measureEndYear) {
        if (items == null || items.isEmpty()) {
            return false;
        }
        for (T item : items) {
            if (isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
                    yearExtractor.applyAsInt(item),
                    measureStartYear,
                    measureEndYear,
                    cellIntegerExtractor.apply(item))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOutsideInclusiveYearRange(int year, int measureStartYear, int measureEndYear) {
        return year < measureStartYear || year > measureEndYear;
    }

    private static boolean isBlankOrZeroLike(String value) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return "0".equals(value.trim());
    }

    private static boolean isBlankOrZeroLike(Integer value) {
        return value == null || value == 0;
    }

    private static void requireSameSizeNonNull(List<?> a, List<?> b) {
        if (a == null || b == null) {
            throw new IllegalArgumentException("lists must not be null");
        }
        if (a.size() != b.size()) {
            throw new IllegalArgumentException("lists must have the same size: " + a.size() + " vs " + b.size());
        }
    }
}
