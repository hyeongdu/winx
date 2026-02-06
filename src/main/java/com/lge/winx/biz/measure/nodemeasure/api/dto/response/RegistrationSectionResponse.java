package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Registration section DTO")
public class RegistrationSectionResponse {

    @Schema(description = "Module node")
    private NodeRefResponse module;

    @Schema(description = "Workstream node")
    private NodeRefResponse workstream;

    @Schema(description = "Project node")
    private NodeRefResponse project;

    @Schema(description = "Initiative node")
    private NodeRefResponse initiative;

    @Schema(description = "Measure name", example = "Cost Optimization")
    private String measureName;

    @Schema(description = "Measure type")
    private ComCodeResponse measureType;

    @Schema(description = "Legal entity (code/name)")
    private ComCodeResponse legalEntity;

    @Schema(description = "Cost center (code/name)")
    private ComCodeResponse costCenter;

    @Schema(description = "Status (code/name)")
    private ComCodeResponse status;

    @Schema(description = "Measure owner")
    private UserRefResponse measureOwner;

    @Schema(description = "Period start", example = "2025년")
    private String periodStart;

    @Schema(description = "Period end", example = "2025년")
    private String periodEnd;

    @Schema(description = "Approval histories")
    private List<ApprovalHistoryDto> approvalHistories;
}
