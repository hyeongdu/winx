package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferListResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureOwnerTransferRequestListRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerTransferRequestListUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/measure/owner-transfer")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Owner Transfer Query", description = "Measure 소유자 이관 대상 목록 조회")
public class MeasureOwnerTransferQueryController {

    private final MeasureOwnerTransferListUseCase measureOwnerTransferListUseCase;
    private final MeasureOwnerTransferRequestListUseCase measureOwnerTransferRequestListUseCase;

    @Operation(summary = "Measure 소유자 이관 대상 목록 조회", description = "nodeBusinessId 필수. keyword(Tracking ID/Name/Owner Name), moduleId/workstreamId/projectId/initiativeId 선택. 정렬 허용 필드: regDtm, updDtm, trackingId, name, measureLevelCode")
    @GetMapping("/list")
    public BaseResDto<Page<MeasureOwnerTransferListResponse>> getOwnerTransferList(
            @ParameterObject @Valid MeasureOwnerTransferListRequest request) {
        return BaseResDto.success(measureOwnerTransferListUseCase.getList(request));
    }

    @Operation(summary = "이관 신청 요청 중 목록 조회", description = "nodeBusinessId 필수. PMO/ADMIN은 해당 사업 전체, 그 외는 본인(measureOwner) Measure만. 항목에 measure_approval.id(approvalId) 포함")
    @GetMapping("/request")
    public BaseResDto<List<MeasureOwnerTransferRequestItemResponse>> getRequestList(
            @ParameterObject @Valid MeasureOwnerTransferRequestListRequest request) {
        return BaseResDto.success(measureOwnerTransferRequestListUseCase.getRequestList(request.getNodeBusinessId(), request.getLang()));
    }
}
