package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 소유자 이관 대상 목록 한 건 응답")
@ToString
public class MeasureOwnerTransferListResponse {

    @Schema(description = "MEASURE_ID")
    private Long measureId;

    @Schema(description = "MEASURE_TRACKING_ID")
    private String measureTrackingId;

    @Schema(description = "MEASURE_NAME")
    private String measureName;

    @Schema(description = "MODULE NAME")
    private String moduleName;

    @Schema(description = "WORKSTREAM NAME")
    private String workstreamName;

    @Schema(description = "PROJECT NAME")
    private String projectName;

    @Schema(description = "INITIATIVE NAME")
    private String initiativeName;

    @Schema(description = "현재 OWNER ID")
    private Long currentOwnerId;

    @Schema(description = "현재 OWNER 이름")
    private String currentOwnerName;

    @Schema(description = "현재 OWNER 직책 코드 (user.position_code)")
    private String currentOwnerPositionCode;

    @Schema(description = "현재 OWNER 직책 명")
    private String currentOwnerPositionName;

    @Schema(description = "MEASURE LEVEL code")
    private String measureLevelCode;

    @Schema(description = "gate level 명")
    private String gateLevelName;

    @Schema(description = "measure_status_code 코드")
    private String measureStatusCode;

    @Schema(description = "measure_status_code 명")
    private String measureStatusName;

    @Schema(description = "approval status code (권한이관)")
    private String approvalStatusCode;

    @Schema(description = "approval status name (권한이관)")
    private String approvalStatusName;

    @Schema(description = "approval id (권한이관 승인 건 ID)")
    private Long approvalId;

    @Schema(description = "권한이관 요청 중 여부 (요청중인지 확인 가능)")
    private Boolean ownerTransferRequest;

    @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
    private Boolean isSecure;
}
