package com.lge.winx.biz.measure.massupload.application.support;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.fx.domain.enums.CurrencyCode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Mass Upload 엑셀 Currency 셀 값 → 시스템 통화 코드 변환.
 * <p>예: "KRW(백만원)" → "KRW", "USD" → "USD". 영문 단일 필드(Currency)는 괄호 등 접미어 제거 후 3자리 코드로 반환.</p>
 * <p>Potential 시트 금액은 통화별 단위로 입력됨: KRW(백만원)=1→100만원, USD(1,000)=1→1,000, EUR(1,000)=1→1,000.
 * 적용 단계에서는 셀 값을 소수 셋째 자리에서 절사한 뒤 이 배수를 곱한다({@link com.lge.winx.biz.measure.massupload.application.apply.MassUploadApplyCellSupport#truncatePotentialSheetAmount}).</p>
 */
public final class MassUploadCurrencyResolver {

    /** 시트·DB 모두 통화가 없을 때 {@code node_measure.currency_code} 기본값 */
    public static final String DEFAULT_MEASURE_CURRENCY_CODE = CurrencyCode.KRW.getCode();

    private static final Pattern CODE_PREFIX = Pattern.compile("^([A-Za-z]{3}).*");

    /** KRW(백만원): 시트 1 = 1,000,000원 */
    private static final BigDecimal MULTIPLIER_KRW = new BigDecimal("1000000");
    /** USD(1,000), EUR(1,000): 시트 1 = 1,000 */
    private static final BigDecimal MULTIPLIER_THOUSAND = new BigDecimal("1000");

    private MassUploadCurrencyResolver() {
    }

    /**
     * 엑셀 입력값을 통화 코드로 변환. null/blank면 null. "KRW(백만원)" 형태는 앞 3자리만 사용.
     *
     * @param cellValue 엑셀 셀 값 (예: KRW, KRW(백만원), USD)
     * @return 3자리 통화 코드 또는 null
     */
    public static String toCurrencyCode(String cellValue) {
        if (cellValue == null || cellValue.isBlank()) {
            return null;
        }
        String trimmed = cellValue.trim();
        if (trimmed.length() >= 3) {
            var matcher = CODE_PREFIX.matcher(trimmed);
            if (matcher.matches()) {
                return matcher.group(1).toUpperCase();
            }
        }
        return trimmed.length() == 3 ? trimmed.toUpperCase() : null;
    }

    /**
     * 인자 순서대로 첫 non-blank 통화 코드를 쓰고, 모두 없으면 {@link CurrencyCode#KRW}.
     * <p>예: 시트 파싱값 → DB 기존값 → 기본 통화.</p>
     */
    public static String coalesceMeasureCurrency(String... codes) {
        if (codes != null) {
            for (String c : codes) {
                if (c != null && !c.isBlank()) {
                    return c;
                }
            }
        }
        return DEFAULT_MEASURE_CURRENCY_CODE;
    }

    /**
     * Potential 시트 금액 단위 배수. 시트 값은 소수 3째 자리 절사 후 이 배수를 곱해 저장한다.
     * <ul>
     *   <li>KRW(백만원): 1 → 1,000,000</li>
     *   <li>USD(1,000), EUR(1,000): 1 → 1,000</li>
     *   <li>그 외: 1 (변환 없음)</li>
     * </ul>
     *
     * @param currencyCode Measure 통화 코드 (KRW, USD, EUR 등)
     * @return 배수 (null이거나 미지원 통화면 BigDecimal.ONE)
     */
    public static BigDecimal getPotentialAmountMultiplier(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return BigDecimal.ONE;
        }
        String upper = currencyCode.trim().toUpperCase();
        if (CurrencyCode.KRW.getCode().equals(upper)) {
            return MULTIPLIER_KRW;
        }
        if (CurrencyCode.USD.getCode().equals(upper) || CurrencyCode.EUR.getCode().equals(upper)) {
            return MULTIPLIER_THOUSAND;
        }
        return BigDecimal.ONE;
    }

    /**
     * Potential 시트 행들에서 통화를 하나로 통일해 반환합니다.
     * 빈 셀·해석 불가·행 간 불일치 시 empty.
     */
    public static Optional<String> unifiedCurrencyFromPotentialRows(List<PotentialUploadRowDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Optional.empty();
        }
        String first = null;
        for (PotentialUploadRowDto row : rows) {
            if (row == null || row.getCells() == null) {
                return Optional.empty();
            }
            String raw = MassUploadCellUtil.getCellValueByHeader(row.getCells(), MassUploadHeader.CURRENCY);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            String code = toCurrencyCode(raw);
            if (code == null || code.isBlank()) {
                return Optional.empty();
            }
            if (first == null) {
                first = code;
            } else if (!first.equalsIgnoreCase(code)) {
                return Optional.empty();
            }
        }
        return Optional.of(first);
    }
}
