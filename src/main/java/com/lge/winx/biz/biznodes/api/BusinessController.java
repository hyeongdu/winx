package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Businesses", description = "사업 카드 조회 API")
@RestController
@RequestMapping("/v2/businesses")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
public class BusinessController {

    private final BusinessCardQueryUseCase businessCardQueryUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @Operation(
            summary = "사업 카드 목록 조회",
            description = "로그인 사용자 기준으로 사업 카드 목록을 조회합니다. "
                    + "Admin은 숨김 처리 여부와 관계없이 모든 사업이 노출되며, "
                    + "그 외 권한은 숨김 처리된 사업(is_hidden=TRUE)은 제외됩니다."
    )
    @GetMapping
    public BaseResDto<List<BusinessCardResponse>> getBusinessCards() {
        return BaseResDto.success(businessCardQueryUseCase.getBusinessCards());
    }

    @Operation(summary = "사업별 TEMP 경로 조회", description = "사업 ID 기준 TEMP 경로 컨텍스트를 조회합니다.")
    @GetMapping("/{businessId}/temp-context")
    public BaseResDto<InitiativeContextDto> getTempContext(
            @Parameter(description = "사업 ID", example = "1") @PathVariable Long businessId) {
        return BaseResDto.success(tempInitiativeContextQueryUseCase.getTempContext(businessId));
    }
}
