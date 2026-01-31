package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateImplementationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateRealizationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;

public interface MeasureApprovalRequestCommandUseCase {

    void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request);

    /** IDENTIFICATION(IL1) 승인 요청: 승인 요청 → (measure 등록) → 승인 요청 처리. 반환: 해당 measure DTO(NodeMeasureResponse) */
    NodeMeasureResponse createIdentificationApprovalRequest(CreateIdentificationApprovalRequest request);

    /** PLAN(IL2) 승인 요청 — 상세 계획 GATE */
    void createPlanApprovalRequest(CreatePlanApprovalRequest request);

    /** IMPLEMENTATION(IL3) 승인 요청 — 구현 GATE */
    void createImplementationApprovalRequest(CreateImplementationApprovalRequest request);

    /** REALIZATION(IL4) 승인 요청 — 실현 GATE */
    void createRealizationApprovalRequest(CreateRealizationApprovalRequest request);

    void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request);
}
