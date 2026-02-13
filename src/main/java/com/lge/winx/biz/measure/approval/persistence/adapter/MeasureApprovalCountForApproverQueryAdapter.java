package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCountForApproverQueryPort;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureApprovalListQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 승인 대상자(approver) 기준 건수 조회 Adapter.
 */
@Repository
@RequiredArgsConstructor
public class MeasureApprovalCountForApproverQueryAdapter implements MeasureApprovalCountForApproverQueryPort {

    private final MeasureApprovalListQueryRepository measureApprovalListQueryRepository;

    @Override
    public long countPendingApprovalsForApprover(Long businessId, Integer year, Long approverUserId) {
        return measureApprovalListQueryRepository.countPendingApprovalsForApprover(businessId, year, approverUserId);
    }
}
