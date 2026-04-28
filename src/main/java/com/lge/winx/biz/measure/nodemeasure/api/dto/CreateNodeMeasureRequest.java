package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 생성")
public class CreateNodeMeasureRequest {

    @NotBlank
    @Schema(description = "Measure Name")
    private String name;

    @NotNull
    @Schema(description = "사업 ID")
    private Long businessId;

    @Schema(description = "Description")
    private String description;

    @Schema(description = "모듈 ID")
    private Long moduleId;

    @Schema(description = "WS ID")
    private Long workstreamId;

    @Schema(description = "PRJ ID")
    private Long projectId;

    @Schema(description = "INI ID")
    private Long initiativeId;

    @NotNull
    @Schema(description = "Measure Owner ID")
    private Long measureOwnerId;

    @Schema(description = "Currency code (KRW, USD, EUR). Default KRW if blank.")
    private String currency;

    @Schema(description = "PMO ID")
    private Long pmoId;

    @Schema(description = "Module Leader ID")
    private Long moduleLeaderId;

    @Schema(description = "Controller ID")
    private Long moduleControllerId;

    @Schema(description = "Board Coach ID")
    private Long boardCoachId;

    @Schema(description = "노드 권한 상속 해제 여부")
    private Boolean isAuthInheritanceDetached;
}
