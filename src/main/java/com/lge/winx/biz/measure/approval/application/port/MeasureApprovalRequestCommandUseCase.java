package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateImplementationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateRealizationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface MeasureApprovalRequestCommandUseCase {

    void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request);

    /** IDENTIFICATION→PLAN(IL1): 00→01 승인 요청. 승인 요청 → (measure 등록) → 승인 요청 처리. 반환: 해당 measure DTO(NodeMeasureResponse) */
    NodeMeasureResponse createIdentificationApprovalRequest(CreateIdentificationApprovalRequest request);

    /** PLAN→IMPLEMENTATION(IL2): 01→02 승인 요청 — 상세 계획 GATE (multipart: request + 첨부파일 docList) */
    void createPlanApprovalRequest(CreatePlanApprovalRequest request, List<MultipartFile> docList);

    /** IMPLEMENTATION→REALIZATION(IL3): 02→03 승인 요청 — 구현 GATE */
    void createImplementationApprovalRequest(CreateImplementationApprovalRequest request);

    /** REALIZATION→REALIZATION_APPROVED(IL4): 03→04 승인 요청 — 실현 GATE */
    void createRealizationApprovalRequest(CreateRealizationApprovalRequest request);

    void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request);
}
