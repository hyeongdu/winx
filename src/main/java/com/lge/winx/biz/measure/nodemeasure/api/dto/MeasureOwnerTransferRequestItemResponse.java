package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "이관 신청 요청 중 한 건 응답")
@ToString
public class MeasureOwnerTransferRequestItemResponse {

    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Measure Tracking ID")
    private String measureTrackingId;

    @Schema(description = "Measure Name")
    private String measureName;

    @Schema(description = "Measure Owner ID")
    private Long measureOwnerId;

    @Schema(description = "Measure Owner Name")
    private String measureOwnerName;

    @Schema(description = "신청일")
    private LocalDateTime requestDate;
}
