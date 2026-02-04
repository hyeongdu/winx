package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateImplementationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateRealizationApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalRequestCommandUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 승인 요청 생성 (RequestCommand) — drop / 권한이관 / level-up(IL1~IL4) 별 API.
 * 레벨 상향: approval_sequence_level1~4.mermaid 기준, 1) 이중 요청 방지 2) Port 레벨 상승 정보값 확인 3) Persistence.
 */
@RestController
@RequestMapping("/v2/measures/approvals/requests")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Request", description = "승인 요청 생성 API (drop, 권한이관, 레벨상향)")
public class MeasureApprovalRequestCommandController {

    private final MeasureApprovalRequestCommandUseCase measureApprovalRequestCommandUseCase;

    @Operation(summary = "Measure DROP 요청")
    @PostMapping("/drop")
    public BaseResDto<NodeMeasureResponse> createMeasureDropApprovalRequest(
            @Valid @RequestBody CreateMeasureDropApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createMeasureDropApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 00→01(IDENTIFICATION→PLAN) 승인 요청 — 식별 GATE (level1 mermaid). req: measure_id, comment. 반환: measureId")
    @PostMapping("/level-up/identification")
    public BaseResDto<NodeMeasureResponse> createIdentificationApprovalRequest(
            @Valid @RequestBody CreateIdentificationApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createIdentificationApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 01→02(PLAN→IMPLEMENTATION) 승인 요청 — 상세 계획 GATE (level2 mermaid). req: measure_id, comment. 반환: measureId")
    @PostMapping("/level-up/plan")
    public BaseResDto<NodeMeasureResponse> createPlanApprovalRequest(
            @Valid @RequestBody CreatePlanApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createPlanApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 02→03(IMPLEMENTATION→REALIZATION) 승인 요청 — 구현 GATE (level3 mermaid). req: measure_id, comment. 반환: measureId")
    @PostMapping("/level-up/implementation")
    public BaseResDto<NodeMeasureResponse> createImplementationApprovalRequest(
            @Valid @RequestBody CreateImplementationApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createImplementationApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 03→04(REALIZATION→REALIZATION_APPROVED) 승인 요청 — 실현 GATE (level4 mermaid). req: measure_id, comment. 반환: measureId")
    @PostMapping("/level-up/realization")
    public BaseResDto<NodeMeasureResponse> createRealizationApprovalRequest(
            @Valid @RequestBody CreateRealizationApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createRealizationApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure 권한(Owner) 이관 요청")
    @PostMapping("/measure-owner-transfer")
    public BaseResDto<Boolean> createMeasureOwnerTransferApprovalRequest(
            @Valid @RequestBody CreateMeasureOwnerTransferApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureOwnerTransferApprovalRequest(request);
        return BaseResDto.success(true);
    }
}
