package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL2Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL3Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL4Request;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.shared.res.BaseResDto;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/measures/approvals/requests")
@RequiredArgsConstructor
public class MeasureApprovalRequestCommandController {

    private final MeasureApprovalRequestCommandUseCase measureApprovalRequestCommandUseCase;

    /**
     * Measure 폐기(drop) 요청
     */
    @Hidden
    @PostMapping("/drop")
    public BaseResDto<Object> createMeasureDropApprovalRequest(
            @Valid @RequestBody CreateMeasureDropApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureDropApprovalRequest(request);
        return BaseResDto.success();
    }

    /**
     * Measure Level Up IL1 승인 요청
     * 반환: 해당 measure에 대한 NodeMeasureResponse (현재는 기존 measure 조회 결과, 추후 measure usecase 반환값으로 대체 예정)
     */
    @PostMapping("/level-up/il1")
    public BaseResDto<NodeMeasureResponse> createMeasureLevelUpIL1ApprovalRequest(
            @Valid @RequestBody CreateMeasureLevelUpIL1Request request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createMeasureLevelUpIL1ApprovalRequest(request);
        return BaseResDto.success(result);
    }

    /**
     * Measure Level Up IL2 승인 요청
     */
    @PostMapping("/level-up/il2")
    public BaseResDto<Object> createMeasureLevelUpIL2ApprovalRequest(
            @Valid @RequestBody CreateMeasureLevelUpIL2Request request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureLevelUpIL2ApprovalRequest(request);
        return BaseResDto.success();
    }

    /**
     * Measure Level Up IL3 승인 요청
     */
    @PostMapping("/level-up/il3")
    public BaseResDto<Object> createMeasureLevelUpIL3ApprovalRequest(
            @Valid @RequestBody CreateMeasureLevelUpIL3Request request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureLevelUpIL3ApprovalRequest(request);
        return BaseResDto.success();
    }

    /**
     * Measure Level Up IL4 승인 요청 (자동)
     */
    @PostMapping("/level-up/il4")
    public BaseResDto<Object> createMeasureLevelUpIL4ApprovalRequest(
            @Valid @RequestBody CreateMeasureLevelUpIL4Request request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureLevelUpIL4ApprovalRequest(request);
        return BaseResDto.success();
    }

    /**
     * Measure 권한(Owner) 이관 요청
     */
    @Hidden
    @PostMapping("/measure-owner-transfer")
    public BaseResDto<Object> createMeasureOwnerTransferApprovalRequest(
            @Valid @RequestBody CreateMeasureOwnerTransferApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureOwnerTransferApprovalRequest(request);
        return BaseResDto.success();
    }
}
