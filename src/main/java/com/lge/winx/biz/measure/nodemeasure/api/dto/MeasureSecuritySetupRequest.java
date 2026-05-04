package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "보안 설정: 다건 Measure에 is_secure 적용 및 열람자 전체 치환(빈 목록이면 reader만 제거)")
public class MeasureSecuritySetupRequest {

    @NotNull
    @Schema(description = "사업 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @NotEmpty
    @Schema(description = "대상 Measure ID 목록", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> nodeMeasureIds;

    @Schema(description = "열람 허용 사용자 ID (없거나 빈 배열이면 보안 플래그만 true, 기존 reader 행은 제거)")
    private List<Long> readerIds = new ArrayList<>();
}
