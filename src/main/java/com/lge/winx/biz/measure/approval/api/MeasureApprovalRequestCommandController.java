package com.lge.winx.biz.measure.approval.api;

import com.lge.winx.biz.measure.approval.api.dto.CreateLevelUpApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.LevelUpApprovalRequestCommand;
import com.lge.winx.biz.measure.approval.application.port.LevelUpApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureDropApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferApprovalRequestUseCase;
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

    private final MeasureDropApprovalRequestUseCase dropApprovalRequestUseCase;
    private final MeasureOwnerTransferApprovalRequestUseCase ownerTransferApprovalRequestUseCase;
    private final LevelUpApprovalRequestUseCase levelUpApprovalRequestUseCase;

    @Operation(summary = "Measure DROP 요청")
    @PostMapping("/drop")
    public BaseResDto<NodeMeasureResponse> createMeasureDropApprovalRequest(
            @Valid @RequestBody CreateMeasureDropApprovalRequest request
    ) {
        NodeMeasureResponse result = dropApprovalRequestUseCase.execute(request);
        return BaseResDto.success(result);
    }

    @Operation(summary = "레벨상향 승인 요청. req: nodeMeasureId, comment, fromMeasureLevelCode(요청 시점 레벨). 내부에서 목표 레벨 유도 후 레벨별 처리.")
    @PostMapping("/level-up")
    public BaseResDto<NodeMeasureResponse> createLevelUpApprovalRequest(
            @Valid @RequestBody CreateLevelUpApprovalRequest request
    ) {
        LevelUpApprovalRequestCommand command = LevelUpApprovalRequestCommand.builder()
                .measureId(request.getNodeMeasureId())
                .comment(request.getComment())
                .fromMeasureLevelCode(request.getMeasureLevelCode())
                .build();
        NodeMeasureResponse result = levelUpApprovalRequestUseCase.execute(command);
        return BaseResDto.success(result);
    }

    @Operation(summary = "Measure 권한(Owner) 이관 요청")
    @PostMapping("/measure-owner-transfer")
    public BaseResDto<Boolean> createMeasureOwnerTransferApprovalRequest(
            @Valid @RequestBody CreateMeasureOwnerTransferApprovalRequest request
    ) {
        ownerTransferApprovalRequestUseCase.execute(request);
        return BaseResDto.success(true);
    }
}
