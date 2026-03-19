package com.lge.winx.biz.measure.coststructure.api;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureAccountQueryUseCase;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureQueryUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Cost Structure", description = "Cost Structure 조회 API")
@RestController
@RequestMapping("/v2/cost-structure")
@RequiredArgsConstructor
@Validated
public class CostStructureController {

    private final CostStructureQueryUseCase costStructureQueryUseCase;
    private final CostStructureAccountQueryUseCase costStructureAccountQueryUseCase;

    @Operation(summary = "Cost Structure 조회", description = "세별/계정/기간/년도/DisplayType 필터 기반 Cost Structure 조회. " +
            "계정별 소계 행(SUBTOTAL) 및 전체 합계 행(TOTAL)을 포함하여 응답합니다.")
    @GetMapping
    public CostStructureResponse getCostStructure(
            @ParameterObject @ModelAttribute CostStructureSearchRequest request) {
        return costStructureQueryUseCase.getCostStructure(request);
    }

    @Operation(summary = "Cost Structure 계정별 Measure 목록 조회",
            description = "accountCode와 businessId 기준으로 해당 계정의 Measure 목록을 조회합니다. DisplayType에 따라 PLAN/ACTFC/BOTH 금액을 응답합니다.")
    @GetMapping("/account")
    public CostStructureAccountResponse getCostStructureByAccount(
            @ParameterObject @ModelAttribute CostStructureAccountRequest request) {

        return costStructureAccountQueryUseCase.getCostStructureByAccount(request);
    }
}
