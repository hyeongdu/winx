package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "FX Rate 관리 조회 응답 (4개 통화쌍 고정: USD→KRW, EUR→KRW, KRW→USD, KRW→EUR)")
public class FxRateManageQueryResponse {

    @Schema(description = "통화쌍별 환율 목록 (순서: USD-KRW, EUR-KRW, KRW-USD, KRW-EUR)")
    private final List<FxRateManageItemResponse> items;
}
