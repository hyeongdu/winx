package com.lge.winx.biz.measure.approval.application.port;

import java.util.List;

/**
 * 전체 승인 요청 조회 UseCase (ApprovalCommand - 조회)
 */
public interface MeasureApprovalApprovalCommandUseCase {

    List<Object> getAllApprovals(int page, int size);
}
