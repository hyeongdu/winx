package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalCountForApproverUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCountForApproverQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사업·연도 기준 로그인 사용자의 승인 대상(요청 상태) 건수 조회 Service.
 * <p>
 * context 사용자가 해당 사업에 속한지 검증한 뒤,
 * 해당 연도·사업에 속한 measure의 승인 기록 중 요청(REQUEST) 상태이고
 * 현재 사용자가 승인 대상자(measure_approver 요청 상태)인 건의 개수를 반환한다.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureApprovalCountForApproverService implements MeasureApprovalCountForApproverUseCase {

    private final MeasureApprovalCountForApproverQueryPort measureApprovalCountForApproverQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;

    @Override
    public long myApprovalCount(Long nodeBusinessId, Integer year) {
        if (nodeBusinessId == null || year == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Long contextUserId = ContextInfoUtil.getContextMemberNoToLong();
        Optional<String> roleCodeOpt = userBusinessQueryPort.findRoleCode(contextUserId, nodeBusinessId);
        if (roleCodeOpt.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_BUSINESS_ACCESS_DENIED);
        }
        return measureApprovalCountForApproverQueryPort.countPendingApprovalsForApprover(nodeBusinessId, year, contextUserId);
    }
}
