package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateImplementationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateRealizationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;

public interface MeasureApprovalRequestCommandUseCase {

    /** Measure 폐기(drop) 승인 요청. approval_sequence_drop.mermaid. 반환: measureId(NodeMeasureResponse) */
    NodeMeasureResponse createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request);

    /** IDENTIFICATION→PLAN(IL1): 00→01 승인 요청. approval_sequence_level1.mermaid. req: measure_id, comment. 반환: measureId(NodeMeasureResponse) */
    NodeMeasureResponse createIdentificationApprovalRequest(CreateIdentificationApprovalRequest request);

    /** PLAN→IMPLEMENTATION(IL2): 01→02 승인 요청 — 상세 계획 GATE. approval_sequence_level2.mermaid. req: measure_id, comment. 반환: measureId(NodeMeasureResponse) */
    NodeMeasureResponse createPlanApprovalRequest(CreatePlanApprovalRequest request);

    /** IMPLEMENTATION→REALIZATION(IL3): 02→03 승인 요청 — 구현 GATE. approval_sequence_level3.mermaid. req: measure_id, comment. 반환: measureId(NodeMeasureResponse) */
    NodeMeasureResponse createImplementationApprovalRequest(CreateImplementationApprovalRequest request);

    /** REALIZATION→REALIZATION_APPROVED(IL4): 03→04 승인 요청 — 실현 GATE. approval_sequence_level4.mermaid. req: measure_id, comment. 반환: measureId(NodeMeasureResponse) */
    NodeMeasureResponse createRealizationApprovalRequest(CreateRealizationApprovalRequest request);

    /** REALIZATION→REALIZATION_APPROVED(IL4): 03→04 승인 요청 — 실현 GATE. approval_sequence_level4.mermaid. req: measure_id, comment. */
    void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request);
}
