package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * IL0/IL1 Measure 임시저장 시 lookup(사업별 effective active 포함) 및 Legal Entity(마스터 활성) 코드 검증.
 * <p>Legal Entity는 {@code legal_entity} 마스터만 존재하며 사업별 오버라이드 테이블은 없다.</p>
 */
@Component
@RequiredArgsConstructor
public class NodeMeasureTemporarySaveLookupActiveValidator {

    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final ComCodeQueryPort comCodeQueryPort;

    /** IL0 요청: Measure Type·Legal Entity (비어 있으면 검증 생략). */
    public void validateIl0Request(Long nodeBusinessId, SaveNodeMeasureTemporaryRequest request) {
        if (nodeBusinessId == null || request == null) {
            return;
        }
        assertActiveMeasureTypeCode(nodeBusinessId, request.getMeasureTypeCode());
        assertActiveLegalEntityCode(request.getLegalEntityCode());
    }

    /** IL1 요청: 맞춤/빈도/헤더 계정 (비어 있으면 검증 생략 — IL1 단계 부분 저장 허용). */
    public void validateIl1Request(Long nodeBusinessId, SaveNodeMeasureTemporaryIL1Request request) {
        if (nodeBusinessId == null || request == null) {
            return;
        }
        assertActiveMeasureCustomizedCode(nodeBusinessId, request.getMeasureCustomizedCode());
        assertActiveMeasureFrequencyCode(nodeBusinessId, request.getMeasureFrequencyCode());
        assertActiveMeasureAccountCode(nodeBusinessId, request.getMeasureAccountCode());
    }

    /** 완결성(IL0 저장값): 과제유형·LE — 값이 있는 경우만 사업별 활성(LE는 마스터 활성) 검증. */
    public void validateActiveLookupCodesForCompletenessIl0(Long nodeBusinessId, NodeMeasure measure) {
        if (nodeBusinessId == null || measure == null) {
            return;
        }
        assertActiveMeasureTypeCode(nodeBusinessId, measure.getMeasureTypeCode());
        assertActiveLegalEntityCode(measure.getMeasureLegalEntityCode());
    }

    /**
     * 완결성(IL1 저장값): 빈도·맞춤·헤더 계정 및 Potential Plan 행별 계정.
     * 값이 있는 코드만 검증.
     */
    public void validateActiveLookupCodesForCompletenessIl1(
            Long nodeBusinessId,
            NodeMeasure measure,
            List<MeasurePotentialPlan> potentialPlans) {
        if (nodeBusinessId == null || measure == null) {
            return;
        }
        assertActiveMeasureFrequencyCode(nodeBusinessId, measure.getMeasureFrequencyCode());
        assertActiveMeasureCustomizedCode(nodeBusinessId, measure.getMeasureCustomizedCode());
        assertActiveMeasureAccountCode(nodeBusinessId, measure.getMeasureAccountCode());
        if (potentialPlans == null || potentialPlans.isEmpty()) {
            return;
        }
        for (MeasurePotentialPlan plan : potentialPlans) {
            assertActiveMeasureAccountCode(nodeBusinessId, plan != null ? plan.getMeasureAccountCode() : null);
        }
    }

    /**
     * 완결성(IL2 실행 Potential): 행별 계정 코드가 사업 기준 활성 Measure Account 에 포함되는지 검증.
     */
    public void validateActiveLookupCodesForCompletenessIl2(
            Long nodeBusinessId,
            List<MeasurePotential> potentials) {
        if (nodeBusinessId == null || potentials == null || potentials.isEmpty()) {
            return;
        }
        for (MeasurePotential p : potentials) {
            assertActiveMeasureAccountCode(nodeBusinessId, p != null ? p.getMeasureAccountCode() : null);
        }
    }

    private void assertActiveMeasureTypeCode(Long nodeBusinessId, String raw) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String code = raw.trim();
        if (!activeMeasureTypeCodes(nodeBusinessId).contains(code)) {
            throwInactiveOrDisallowedLookup();
        }
    }

    private void assertActiveMeasureCustomizedCode(Long nodeBusinessId, String raw) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String code = raw.trim();
        if (!activeMeasureCustomizedCodes(nodeBusinessId).contains(code)) {
            throwInactiveOrDisallowedLookup();
        }
    }

    private void assertActiveMeasureFrequencyCode(Long nodeBusinessId, String raw) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String code = raw.trim();
        if (!activeMeasureFrequencyCodes(nodeBusinessId).contains(code)) {
            throwInactiveOrDisallowedLookup();
        }
    }

    private void assertActiveMeasureAccountCode(Long nodeBusinessId, String raw) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String code = raw.trim();
        if (!activeMeasureAccountCodes(nodeBusinessId).contains(code)) {
            throwInactiveOrDisallowedLookup();
        }
    }

    private void assertActiveLegalEntityCode(String raw) {
        if (!StringUtils.hasText(raw)) {
            return;
        }
        String code = raw.trim();
        List<LegalEntity> found = comCodeQueryPort.findLegalEntitiesByCodes(List.of(code));
        LegalEntity le = found.isEmpty() ? null : found.get(0);
        if (le == null || !Boolean.TRUE.equals(le.getIsActive())) {
            throwInactiveOrDisallowedLookup();
        }
    }

    private Set<String> activeMeasureTypeCodes(Long nodeBusinessId) {
        return lookUpCodeQueryPort.getMeasureTypeByEffectiveActive(nodeBusinessId, true).stream()
                .map(MeasureType::getCode)
                .collect(Collectors.toSet());
    }

    private Set<String> activeMeasureFrequencyCodes(Long nodeBusinessId) {
        return lookUpCodeQueryPort.getMeasureFrequencyByEffectiveActive(nodeBusinessId, true).stream()
                .map(MeasureFrequency::getCode)
                .collect(Collectors.toSet());
    }

    private Set<String> activeMeasureCustomizedCodes(Long nodeBusinessId) {
        return lookUpCodeQueryPort.getMeasureCustomizedByEffectiveActive(nodeBusinessId, true).stream()
                .map(MeasureCustomized::getCode)
                .collect(Collectors.toSet());
    }

    private Set<String> activeMeasureAccountCodes(Long nodeBusinessId) {
        return lookUpCodeQueryPort.getMeasureAccountByIsActive(true, nodeBusinessId).stream()
                .map(MeasureAccount::getCode)
                .collect(Collectors.toSet());
    }

    private static void throwInactiveOrDisallowedLookup() {
        BaseErrorCode code = BaseErrorCode.MEASURE_SAVE_LOOKUP_CODE_INACTIVE_OR_DISALLOWED;
        throw new CustomApiException(code, code.getValue());
    }
}
