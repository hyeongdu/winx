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
    NOT_APPLICABLE("AC0001", "Not Applicable (parent)"),
    /** Not Applicable - 자식 계정 (OH에만 노출되는 Measure용 코드) */
    NOT_APPLICABLE_CHILD("AC0007", "Not Applicable (child)"),
    /** 기타(KPIs) - 부모 계정 (ACCOUNT/POTENTIAL 용도) */
    OTHERS_KPIS("AC0000", "기타(KPIs)"),
    /** 기타(KPIs) - 자식 계정 (ACCOUNT/POTENTIAL 용도) */
    OTHERS_KPIS_CHILD("AC0052", "기타(KPIs)"),
    ;

    private final String code;
    private final String description;

    /**
     * Operating Income 계산 시 제외할 계정 코드.
     * - AC0051: 영업외이익 (Non-Operating)
     * - AC0052: 기타(KPIs) 자식 계정
     */

    public static final Set<String> OPERATING_INCOME_EXCLUDED_CODES =
            Set.of("AC0051", OTHERS_KPIS_CHILD.getCode());

    public static List<String> getCodes() {
        return Arrays.stream(values())
                .map(MeasureAccountExcludedFromManagement::getCode)
                .collect(Collectors.toList());
    }
}

