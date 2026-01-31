package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;

/**
 * 승인자 승인/반려 처리 UseCase (ApproverCommand)
 * — drop / 권한이관 / level-up 별 API 분리, level-up은 application에서 레벨별 분기 처리
 */
public interface MeasureApprovalApproverCommandUseCase {

    void approveDrop(ApproverCommandRequest request);

    void rejectDrop(ApproverCommandRequest request);

    void approveOwnerTransfer(ApproverCommandRequest request);

    void rejectOwnerTransfer(ApproverCommandRequest request);

    void approveLevelUp(ApproverCommandRequest request);

    void rejectLevelUp(ApproverCommandRequest request);
}
