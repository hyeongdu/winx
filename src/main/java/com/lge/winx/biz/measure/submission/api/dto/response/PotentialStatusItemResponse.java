package com.lge.winx.biz.measure.submission.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Potential 현황 행(Row) 응답 DTO")
public class PotentialStatusItemResponse {

    @Schema(description = "행 구분 (Plan / Act/FC / Previous Month / vs Plan / vs PM)", example = "Plan")
    private String category;

    @Schema(description = "통화 코드", example = "USD")
    private String currency;

    @Schema(description = "연도별 월간 금액 상세 목록 (연도 수만큼 컬럼이 추가됨)")
    private List<PotentialStatusDetailResponse> details;
}
