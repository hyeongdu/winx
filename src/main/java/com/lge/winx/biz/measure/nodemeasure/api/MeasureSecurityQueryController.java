package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityAccessResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReadersResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityStaffingResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityAccessQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityDetailQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityReadersQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityStaffingQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
@Tag(name = "V2 Measure security query", description = "Measure 보안(열람) 조회")
public class MeasureSecurityQueryController {

    private final MeasureSecurityStaffingQueryUseCase measureSecurityStaffingQueryUseCase;
    private final MeasureSecurityReadersQueryUseCase measureSecurityReadersQueryUseCase;
    private final MeasureSecurityDetailQueryUseCase measureSecurityDetailQueryUseCase;
    private final MeasureSecurityAccessQueryUseCase measureSecurityAccessQueryUseCase;

    @Operation(
            summary = "Measure 보안 — 현재 사용자 열람 가능 여부",
            description = "isSecure: 보안 Measure 여부. viewerHasReadPermission: 비보안이면 true, 보안이면 해당 사업 PMO/Admin 또는 Measure Staffing 또는 reader 인 경우 true. "
                    + "프론트는 이 값으로 UI·추가 호출 여부를 판단.")
    @GetMapping("/{measureId}/security/access")
    public BaseResDto<MeasureSecurityAccessResponse> getSecurityAccess(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long measureId,
            @Parameter(description = "사업 ID", required = true) @RequestParam Long businessId) {
        return BaseResDto.success(measureSecurityAccessQueryUseCase.getCurrentUserAccess(businessId, measureId));
    }

    @Operation(summary = "Measure 보안 — Staffing 조회", description = "단일 Measure의 PMO·Leader·Controller·Coach·Owner 스냅샷")
    @GetMapping("/{measureId}/security/staffing")
    public BaseResDto<MeasureSecurityStaffingResponse> getSecurityStaffing(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long measureId,
            @Parameter(description = "사업 ID", required = true) @RequestParam Long businessId,
            @Parameter(description = "표시 언어 (ko/en 등)", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        return BaseResDto.success(measureSecurityStaffingQueryUseCase.getStaffing(businessId, measureId, lang));
    }

    @Operation(
            summary = "Measure 보안 — Reader 조회",
            description = "measure_security_user 기준 열람 허용 사용자 목록. 사용자당 id·name·email·department·legalEntity·position만 포함(role·eligible 없음).")
    @GetMapping("/{measureId}/security/readers")
    public BaseResDto<MeasureSecurityReadersResponse> getSecurityReaders(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long measureId,
            @Parameter(description = "사업 ID", required = true) @RequestParam Long businessId,
            @Parameter(description = "표시 언어", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        return BaseResDto.success(measureSecurityReadersQueryUseCase.getReaders(businessId, measureId, lang));
    }

    @Operation(summary = "Measure 보안 — Staffing+Reader 통합 조회", description = "Staffing·Reader 전용 UseCase를 조합한 결과")
    @GetMapping("/{measureId}/security/detail")
    @Hidden
    public BaseResDto<MeasureSecurityDetailResponse> getSecurityDetail(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long measureId,
            @Parameter(description = "사업 ID", required = true) @RequestParam Long businessId,
            @Parameter(description = "표시 언어", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        return BaseResDto.success(measureSecurityDetailQueryUseCase.getDetail(businessId, measureId, lang));
    }
}
