package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "환율 조회 응답 (연도별·월별)")
public class ExchangeRateQueryResponse {

    @Schema(description = "연도별 환율 목록")
    private final List<ExchangeRateByYearResponse> byYear;
}
