package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.response.FreezingOverallResponse;
import com.lge.winx.biz.freezing.application.port.ActiveFreezingQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/freezing-overalls")
@RequiredArgsConstructor
@Tag(name = "V2 Freezing query", description = "Freezing 정보 조회")
public class FreezingQueryController {

    private final ActiveFreezingQueryUseCase activeFreezingQueryUseCase;

    @GetMapping("/active")
    @Operation(summary = "활성 Freezing Overall 조회", description = "businessId로 활성화된 Freezing 기간 조회")
    public BaseResDto<FreezingOverallResponse> getFreezingOverall(
            @Parameter(description = "Business ID", required = true) @RequestParam Long businessId) {
        return BaseResDto.success(activeFreezingQueryUseCase.getActiveFreezingOverall(businessId));
    }
}
