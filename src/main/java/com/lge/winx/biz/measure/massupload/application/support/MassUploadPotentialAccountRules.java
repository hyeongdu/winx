package com.lge.winx.biz.measure.massupload.application.support;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;

/**
 * Potential Upload 시트의 Account(Large) / Account(Medium) 처리 규칙.
 * <p>
 * {@code Account(Large)} 가 Others(KPIs) 계열이면 {@code Account(Medium)} 은 코드 lookup 이 아니라
 * 사용자 입력 텍스트(name)로 취급한다. 그 외에는 {@code Account(Medium)} 을 코드 기반으로 본다.
 * </p>
 */
public final class MassUploadPotentialAccountRules {

    /** 시트에 표시되는 영문 표기 (부모 코드 AC0000 / {@link MeasureAccountExcludedFromManagement#OTHERS_KPIS}) */
    public static final String SHEET_OTHERS_KPIS_DISPLAY_EN = "Others(KPIs)";
    /** DB 설명문과 동일한 한글 표기 */
    public static final String SHEET_OTHERS_KPIS_DISPLAY_KO = "기타(KPIs)";

    private MassUploadPotentialAccountRules() {
    }

    /**
     * Potential 시트 {@code Account(Large)} 셀이 Others(KPIs) 부모 계정을 가리키는지 여부.
     * <ul>
     *   <li>코드 문자열 {@code AC0000}</li>
     *   <li>표시문 {@link #SHEET_OTHERS_KPIS_DISPLAY_EN} (대소문자 무시)</li>
     *   <li>표시문 {@link #SHEET_OTHERS_KPIS_DISPLAY_KO}</li>
     * </ul>
     */
    public static boolean isOthersKpisAccountLarge(String cell) {
        if (cell == null || cell.isBlank()) {
            return false;
        }
        String t = cell.trim();
        if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(t)) {
            return true;
        }
        if (SHEET_OTHERS_KPIS_DISPLAY_EN.equalsIgnoreCase(t)) {
            return true;
        }
        return SHEET_OTHERS_KPIS_DISPLAY_KO.equals(t);
    }
}
