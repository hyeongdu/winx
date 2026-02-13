package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalDropQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalDropQueryAdapter implements MeasureApprovalDropQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;

    @Override
    public Optional<MeasureApproval> findRequestDropApprovalByNodeMeasureId(Long nodeMeasureId) {
        return measureApprovalJpaRepository.findFirstByNodeMeasureIdAndApprovalTypeCodeAndApprovalStatusCodeOrderByRequestDateDesc(
                nodeMeasureId, ComApprovalTypeCode.DROP.getCode(), ComApprovalStatusCode.REQUEST.getCode());
    }

    @Override
    public Optional<MeasureApproval> findLatestDropApprovalByNodeMeasureId(Long nodeMeasureId) {
        return measureApprovalJpaRepository.findFirstByNodeMeasureIdAndApprovalTypeCodeOrderByRequestDateDesc(
                nodeMeasureId, ComApprovalTypeCode.DROP.getCode());
    }
}
