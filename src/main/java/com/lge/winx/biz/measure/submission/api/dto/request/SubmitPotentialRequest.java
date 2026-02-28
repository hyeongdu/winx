package com.lge.winx.biz.measure.submission.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;

@Getter
@Schema(description = "제출할 Potential 1건 요청 (Act/FC 행 단위)")
public class SubmitPotentialRequest {

    @Schema(description = "MeasurePotential ID")
    private Long potentialId;

    @Schema(description = "계정 코드", example = "AC0001")
    private String accountCode;

    @Schema(description = "계정명", example = "Revenue")
    private String accountName;

    @Schema(description = "Tracking ID")
    private Integer trackingId;

    @Schema(description = "연도별 월간 금액 상세 목록")
    private List<SubmitPotentialDetailRequest> details;
}
