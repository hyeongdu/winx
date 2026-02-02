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
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 승인 요청 생성 (RequestCommand) — drop / 권한이관 / level-up(IL1~IL4) 별 API
 */
@RestController
@RequestMapping("/v2/measures/approvals/requests")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Approval Request", description = "승인 요청 생성 API (drop, 권한이관, 레벨상향)")
public class MeasureApprovalRequestCommandController {

    private final MeasureApprovalRequestCommandUseCase measureApprovalRequestCommandUseCase;

    @Operation(summary = "Measure 폐기(drop) 요청")
    @Hidden
    @PostMapping("/drop")
    public BaseResDto<Object> createMeasureDropApprovalRequest(
            @Valid @RequestBody CreateMeasureDropApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureDropApprovalRequest(request);
        return BaseResDto.success();
    }

    @Operation(summary = "레벨상향 00→01(IDENTIFICATION→PLAN) 승인 요청 — 식별 GATE, 반환: measureId")
    @PostMapping("/level-up/identification")
    public BaseResDto<NodeMeasureResponse> createIdentificationApprovalRequest(
            @Valid @RequestBody CreateIdentificationApprovalRequest request
    ) {
        NodeMeasureResponse result = measureApprovalRequestCommandUseCase.createIdentificationApprovalRequest(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 PLAN(IL2) 승인 요청 — 상세 계획 GATE (multipart: request + 첨부파일)")
    @PostMapping(value = "/level-up/plan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResDto<Object> createPlanApprovalRequest(
            @RequestPart(value = "request", required = true) @Valid CreatePlanApprovalRequest request,
            @RequestPart(required = false) List<MultipartFile> docList
    ) {
        measureApprovalRequestCommandUseCase.createPlanApprovalRequest(request, docList);
        return BaseResDto.success();
    }

    @Operation(summary = "레벨상향 02→03(IMPLEMENTATION→REALIZATION) 승인 요청 — 구현 GATE")
    @PostMapping("/level-up/implementation")
    public BaseResDto<Object> createImplementationApprovalRequest(
            @Valid @RequestBody CreateImplementationApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createImplementationApprovalRequest(request);
        return BaseResDto.success();
    }

    @Operation(summary = "레벨상향 03→04(REALIZATION→REALIZATION_APPROVED) 승인 요청 — 실현 GATE")
    @PostMapping("/level-up/realization")
    public BaseResDto<Object> createRealizationApprovalRequest(
            @Valid @RequestBody CreateRealizationApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createRealizationApprovalRequest(request);
        return BaseResDto.success();
    }

    @Operation(summary = "Measure 권한(Owner) 이관 요청")
    @Hidden
    @PostMapping("/measure-owner-transfer")
    public BaseResDto<Object> createMeasureOwnerTransferApprovalRequest(
            @Valid @RequestBody CreateMeasureOwnerTransferApprovalRequest request
    ) {
        measureApprovalRequestCommandUseCase.createMeasureOwnerTransferApprovalRequest(request);
        return BaseResDto.success();
    }
}
