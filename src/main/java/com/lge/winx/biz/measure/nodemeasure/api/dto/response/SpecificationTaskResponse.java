package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "구체화 섹션 Task 정보")
public class SpecificationTaskResponse {

    @Schema(description = "Task ID")
    private Long id;

    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Tracking ID")
    private String trackingId;

    @Schema(description = "status code")
    private String statusCode;

    @Schema(description = "status name")
    private String statusName;

    @Schema(description = "Action Plan")
    private String actionPlan;

    @Schema(description = "Issues & Remark")
    private String issuesRemark;

    @Schema(description = "시작일")
    private LocalDate startDate;

    @Schema(description = "종료일")
    private LocalDate endDate;
}