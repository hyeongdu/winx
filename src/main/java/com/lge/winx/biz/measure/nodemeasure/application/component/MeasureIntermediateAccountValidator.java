package com.lge.winx.biz.measure.nodemeasure.application.component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

import lombok.RequiredArgsConstructor;

/**
 * Measure 계정 코드가 {@code measure_account.level = 2}(중계정)인 활성 계정인지 검증한다.
 * <p>lookup 상 {@code level = 1}(대계정·부모)은 모두 불가. Not Applicable 부모·자식·기타(KPIs) 부모 등
 * 시스템에서 막는 코드는 별도 금지 목록으로 먼저 거절한다. AC0052(기타 KPI 자식)는 행 단위 이름을 쓰므로 레벨 검증 생략.</p>
 */
@Component
@RequiredArgsConstructor
public class MeasureIntermediateAccountValidator {

    private static final int INTERMEDIATE_LEVEL = 2;

    private static final String OTHERS_KPIS_CHILD_CODE =
            MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();

    /**
     * level=2여도 Potential/Plan에 쓰면 안 되는 코드(시스템 정책). 그 외 부모(level=1)는 lookup 레벨 검증으로 걸러진다.
     */
    private static final Set<String> FORBIDDEN_ACCOUNT_CODES = Set.of(
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode(),
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode(),
            MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode());

    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    /**
     * @param nodeBusinessId 노드 사업 ID (lookup Fallback에 사용, null 허용)
     * @param accountCodes 검증할 계정 코드 나열 (null·빈 문자열·AC0052는 건너뜀)
     */
    public void validate(Long nodeBusinessId, Iterable<String> accountCodes) {
        if (accountCodes == null) {
            return;
        }
        Set<String> toCheckLevel = new HashSet<>();
        for (String raw : accountCodes) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String code = raw.trim();
            if (FORBIDDEN_ACCOUNT_CODES.contains(code)) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
            if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
                continue;
            }
            toCheckLevel.add(code);
        }
        if (toCheckLevel.isEmpty()) {
            return;
        }
        assertEachIsActiveIntermediate(nodeBusinessId, toCheckLevel);
    }

    /** 활성 lookup에 있고 {@code level = 2}인 코드만 허용 — 부모(level 1) 및 미등록 코드는 전부 거부 */
    private void assertEachIsActiveIntermediate(Long nodeBusinessId, Set<String> codes) {
        List<MeasureAccount> active = lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId);
        Map<String, MeasureAccount> byCode = active.stream()
                .collect(Collectors.toMap(MeasureAccount::getCode, a -> a, (a, b) -> a));
        for (String code : codes) {
            MeasureAccount acc = byCode.get(code);
            if (acc == null) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
            Integer level = acc.getLevel();
            if (level == null || level != INTERMEDIATE_LEVEL) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
        }
    }
}
