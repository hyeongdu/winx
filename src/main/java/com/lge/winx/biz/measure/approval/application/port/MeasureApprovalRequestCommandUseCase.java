package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL2Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL3Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL4Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;

public interface MeasureApprovalRequestCommandUseCase {

    void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request);

    /** IL1 승인 요청: 승인 요청 → (measure 등록) → 승인 요청 처리. 반환: 해당 measure DTO(NodeMeasureResponse) */
    NodeMeasureResponse createMeasureLevelUpIL1ApprovalRequest(CreateMeasureLevelUpIL1Request request);

    void createMeasureLevelUpIL2ApprovalRequest(CreateMeasureLevelUpIL2Request request);

    void createMeasureLevelUpIL3ApprovalRequest(CreateMeasureLevelUpIL3Request request);

    void createMeasureLevelUpIL4ApprovalRequest(CreateMeasureLevelUpIL4Request request);

    void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request);
}
