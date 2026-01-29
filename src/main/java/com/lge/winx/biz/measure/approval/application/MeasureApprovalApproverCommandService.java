package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApproverCommandUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인자 승인/반려 처리 Service (ApproverCommand)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalApproverCommandService implements MeasureApprovalApproverCommandUseCase {

    @Override
    public void approve(Long approvalId, Long approverId) {
        // TODO: 승인자 승인 처리 로직 구현
        // measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT 등
    }

    @Override
    public void reject(Long approvalId, Long approverId) {
        // TODO: 승인자 반려 처리 로직 구현
        // measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT 등
    }
}
