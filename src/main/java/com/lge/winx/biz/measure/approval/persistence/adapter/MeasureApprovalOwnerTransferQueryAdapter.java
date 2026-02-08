package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalOwnerTransferQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureOwnerTransferApproval;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureOwnerTransferApprovalJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureApprovalOwnerTransferQueryAdapter implements MeasureApprovalOwnerTransferQueryPort {

    private final MeasureOwnerTransferApprovalJpaRepository measureOwnerTransferApprovalJpaRepository;

    @Override
    public Optional<MeasureOwnerTransferApproval> findByMeasureApprovalId(Long measureApprovalId) {
        return measureOwnerTransferApprovalJpaRepository.findByMeasureApprovalId(measureApprovalId);
    }
}
