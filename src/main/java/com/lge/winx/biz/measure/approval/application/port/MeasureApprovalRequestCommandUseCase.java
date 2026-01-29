package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL2Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL3Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL4Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;

public interface MeasureApprovalRequestCommandUseCase {

    void createMeasureDropApprovalRequest(CreateMeasureDropApprovalRequest request);

    void createMeasureLevelUpIL1ApprovalRequest(CreateMeasureLevelUpIL1Request request);

    void createMeasureLevelUpIL2ApprovalRequest(CreateMeasureLevelUpIL2Request request);

    void createMeasureLevelUpIL3ApprovalRequest(CreateMeasureLevelUpIL3Request request);

    void createMeasureLevelUpIL4ApprovalRequest(CreateMeasureLevelUpIL4Request request);

    void createMeasureOwnerTransferApprovalRequest(CreateMeasureOwnerTransferApprovalRequest request);
}
