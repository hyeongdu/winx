package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureApprovalJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalQueryAdapter implements MeasureApprovalQueryPort {

    private final MeasureApprovalJpaRepository measureApprovalJpaRepository;

    @Override
    public List<MeasureApproval> findByIdIn(List<Long> ids) {
        return measureApprovalJpaRepository.findAllById(ids);
    }
}
