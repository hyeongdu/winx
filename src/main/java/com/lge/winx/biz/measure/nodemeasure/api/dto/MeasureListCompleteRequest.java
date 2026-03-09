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
@Schema(description = "Measure List 종료 요청")
public class MeasureListCompleteRequest {

    @NotNull(message = "nodeBusinessId는 필수입니다.")
    @Schema(description = "사업 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @NotEmpty(message = "measureIds는 비어 있을 수 없습니다.")
    @Schema(description = "종료 대상 Measure ID 목록", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> measureIds;
}
