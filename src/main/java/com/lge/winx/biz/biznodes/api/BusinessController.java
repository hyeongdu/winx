package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Businesses", description = "사업 카드 조회 API")
@RestController
@RequestMapping("/v2/businesses")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
public class BusinessController {

    private final BusinessCardQueryUseCase businessCardQueryUseCase;

    @Operation(summary = "사업 카드 목록 조회", description = "로그인 사용자 기준으로 사업 카드 목록을 조회합니다.")
    @GetMapping
    public BaseResDto<List<BusinessCardResponse>> getBusinessCards() {
        return BaseResDto.success(businessCardQueryUseCase.getBusinessCards());
    }
}
