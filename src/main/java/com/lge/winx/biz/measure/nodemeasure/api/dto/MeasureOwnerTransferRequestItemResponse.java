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

    @Schema(description = "승인 요청 ID (measure_approval.id)")
    private Long approvalId;

    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Measure Tracking ID")
    private String measureTrackingId;

    @Schema(description = "Measure Name")
    private String measureName;

    @Schema(description = "Measure Owner ID (현재 owner)")
    private Long measureOwnerId;

    @Schema(description = "Measure Owner Name (현재 owner)")
    private String measureOwnerName;

    @Schema(description = "현재 Owner 직책 코드 (user.position_code)")
    private String measureOwnerPositionCode;

    @Schema(description = "현재 Owner 직책 명")
    private String measureOwnerPositionName;

    @Schema(description = "이관받을 Owner ID")
    private Long toOwnerId;

    @Schema(description = "이관받을 Owner Name")
    private String toOwnerName;

    @Schema(description = "이관받을 Owner 직책 코드 (user.position_code)")
    private String toOwnerPositionCode;

    @Schema(description = "이관받을 Owner 직책 명")
    private String toOwnerPositionName;

    @Schema(description = "신청일")
    private LocalDateTime requestDate;

    @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
    private Boolean isSecure;
}
