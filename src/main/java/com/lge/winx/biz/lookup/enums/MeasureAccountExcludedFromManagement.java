package com.lge.winx.biz.lookup.enums;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Measure Account 관리 목록 조회에서 제외할 계정 코드.
 * <p>정합성 기준:
 * <ul>
 *   <li>Not Applicable: OH(Overhead) 측정 영역에만 노출되는 코드로, 일반 Account 관리 화면에서는 노출하지 않음</li>
 *   <li>기타(KPIs): ACCOUNT(Potential) 측정 영역에만 노출되는 코드로, 일반 Account 관리 화면에서는 노출하지 않음</li>
 * </ul>
 */
@Getter
@RequiredArgsConstructor
public enum MeasureAccountExcludedFromManagement {

    /** Not Applicable - 부모 계정 (OH에만 노출되는 Measure용 코드) */
    NOT_APPLICABLE("AC0001", "Not Applicable"),
    /** Not Applicable - 자식 계정 (OH에만 노출되는 Measure용 코드) */
    NOT_APPLICABLE_CHILD("AC0007", "Not Applicable"),
    /** 기타(KPIs) - 부모 계정 (ACCOUNT/POTENTIAL 용도) */
    OTHERS_KPIS("AC0000", "기타(KPIs)"),
    /** 기타(KPIs) - 자식 계정 (ACCOUNT/POTENTIAL 용도) */
    OTHERS_KPIS_CHILD("AC0052", "기타(KPIs)"),
    ;

    private final String code;
    private final String description;

    /**
     * Operating Income 계산 시 제외할 계정 코드.
     * - {@link MeasureSystemAccount#NON_OPERATING_CHILD}: 영업외이익 (Non-Operating)
     * - {@link #OTHERS_KPIS_CHILD}: 기타(KPIs) 자식 계정
     */

    public static final Set<String> OPERATING_INCOME_EXCLUDED_CODES =
            Set.of(MeasureSystemAccount.NON_OPERATING_CHILD.getCode(), OTHERS_KPIS_CHILD.getCode());

    /**
     * 연간 Forecast 스냅샷(IL2+ Potential 월별 합산) 시 제외할 {@code measure_potential.measure_account_code}.
     * Measure 헤더({@code node_measure.measure_account_code})가 아니라 Potential 행의 계정 코드 기준이다.
     */
    public static final Set<String> ANNUAL_FORECAST_SNAPSHOT_EXCLUDED_POTENTIAL_ACCOUNT_CODES = Set.of(
            OTHERS_KPIS_CHILD.getCode(),
            NOT_APPLICABLE_CHILD.getCode(),
            MeasureSystemAccount.NON_OPERATING_CHILD.getCode());

    public static List<String> getCodes() {
        return Arrays.stream(values())
                .map(MeasureAccountExcludedFromManagement::getCode)
                .collect(Collectors.toList());
    }
}

