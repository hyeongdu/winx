package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelUpEligibilityQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 레벨 상승 가능 여부(정보값 충족) 조회 Adapter.
 * fromMeasureLevelCode 기준으로 measure 현재 레벨 검증 후, 레벨별 정보값 검사.
 * measure 없음 → APPROVAL_MEASURE_NOT_FOUND, 레벨 불일치 → APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH, 정보값 미비 → APPROVAL_LEVEL_UP_ELIGIBILITY_NOT_MET.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MeasureLevelUpEligibilityQueryAdapter implements MeasureLevelUpEligibilityQueryPort {

    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;

    @Override
    public NodeMeasureDto getMeasureIfEligibleForLevelUp(Long nodeMeasureId, String fromMeasureLevelCode) {
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("레벨 상승 불가: measure 없음 nodeMeasureId={}", nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
                });
        String currentLevel = measure.getMeasureLevelCode() != null ? measure.getMeasureLevelCode() : "";
        if (!fromMeasureLevelCode.equals(currentLevel)) {
            log.error("레벨 상승 불가: measure 레벨 불일치 nodeMeasureId={} currentLevel={} expectedLevel={}", nodeMeasureId, currentLevel, fromMeasureLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_REQUEST_LEVEL_STAGE_MISMATCH);
        }
        if (!isEligibleForLevelUp(measure, fromMeasureLevelCode)) {
            log.error("레벨 상승 불가: 정보값 미비 nodeMeasureId={} fromLevel={}", nodeMeasureId, fromMeasureLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_LEVEL_UP_ELIGIBILITY_NOT_MET);
        }
        return measure;
    }

    /** 레벨별 상승에 필요한 정보값 검증 (Port에서 레벨별 검사) */
    private boolean isEligibleForLevelUp(NodeMeasureDto measure, String fromMeasureLevelCode) {
        return switch (fromMeasureLevelCode) {
            case "00" -> isEligibleForLevelUp00To01(measure);
            case "01" -> isEligibleForLevelUp01To02(measure);
            case "02" -> isEligibleForLevelUp02To03(measure);
            case "03" -> isEligibleForLevelUp03To04(measure);
            default -> false;
        };
    }

    /** 00→01(IDENTIFICATION→PLAN) 레벨 상승에 필요한 최소 정보값 검증 */
    private boolean isEligibleForLevelUp00To01(NodeMeasureDto measure) {
        return measure.getName() != null && !measure.getName().isBlank()
                && measure.getMeasureOwnerId() != null
                && measure.getStartYear() != null
                && measure.getEndYear() != null;
    }

    /** 01→02(PLAN→IMPLEMENTATION) 레벨 상승에 필요한 정보값 검증 (Adapter 확장 시 구현) */
    private boolean isEligibleForLevelUp01To02(NodeMeasureDto measure) {
        return true;
    }

    /** 02→03(IMPLEMENTATION→REALIZATION) 레벨 상승에 필요한 정보값 검증 (Adapter 확장 시 구현) */
    private boolean isEligibleForLevelUp02To03(NodeMeasureDto measure) {
        return true;
    }

    /** 03→04(REALIZATION→REALIZATION_APPROVED) 레벨 상승에 필요한 정보값 검증 (Adapter 확장 시 구현) */
    private boolean isEligibleForLevelUp03To04(NodeMeasureDto measure) {
        return true;
    }
}
