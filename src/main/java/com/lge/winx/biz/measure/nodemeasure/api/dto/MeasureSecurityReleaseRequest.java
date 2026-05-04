package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "보안 해제: 보안 Measure만 대상(is_secure=false 및 reader 전부 삭제)")
public class MeasureSecurityReleaseRequest {

    @NotNull
    @Schema(description = "사업 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @NotEmpty
    @Schema(description = "대상 Measure ID 목록", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> nodeMeasureIds;
}
