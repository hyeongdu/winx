package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApproverJpaRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLevelApprovalJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalLevelUpQueryAdapter implements MeasureApprovalLevelUpQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;
    private final MeasureLevelApprovalJpaRepository measureLevelApprovalJpaRepository;
    private final MeasureApproverJpaRepository measureApproverJpaRepository;

    @Override
    public Optional<MeasureApproval> findApprovalById(Long measureApprovalId) {
        return measureApprovalJpaRepository.findById(measureApprovalId);
    }

    @Override
    public Optional<MeasureLevelApproval> findLevelApprovalByMeasureApprovalId(Long measureApprovalId) {
        return measureLevelApprovalJpaRepository.findByMeasureApprovalId(measureApprovalId);
    }

    @Override
    public Optional<MeasureApprover> findCurrentRequestApproverByMeasureApprovalId(Long measureApprovalId) {
        return measureApproverJpaRepository.findFirstByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
                measureApprovalId, ComApprovalApproverStatusCode.REQUEST.getCode());
    }

    @Override
    public boolean existsRequestApprovalByMeasureId(Long nodeMeasureId) {
        return measureApprovalJpaRepository.existsByNodeMeasureIdAndApprovalTypeCodeAndApprovalStatusCode(
                nodeMeasureId, ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalStatusCode.REQUEST.getCode());
    }
}
