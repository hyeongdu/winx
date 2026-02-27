package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Schema(description = "Measure Task 계획일 지정 수정 요청")
public class UpdateTaskPlanDateRequest {

    @Schema(description = "Measure ID", example = "1")
    @NotNull(message = "Measure ID는 필수입니다.")
    private Long measureId;

    @Schema(description = "Tracking ID", example = "1")
    @NotNull(message = "Tracking ID는 필수입니다.")
    private Integer trackingId;

    @Schema(description = "계획 시작일", example = "2024-01-01")
    private LocalDate planStartDate;

    @Schema(description = "계획 종료일", example = "2024-12-31")
    private LocalDate planEndDate;

    @Builder
    public UpdateTaskPlanDateRequest(Long measureId, Integer trackingId, LocalDate planStartDate,
            LocalDate planEndDate) {
        this.measureId = measureId;
        this.trackingId = trackingId;
        this.planStartDate = planStartDate;
        this.planEndDate = planEndDate;
    }
}
