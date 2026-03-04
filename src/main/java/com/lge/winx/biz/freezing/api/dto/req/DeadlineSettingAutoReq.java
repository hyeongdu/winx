package com.lge.winx.biz.freezing.api.dto.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeadlineSettingAutoReq {

    @Schema(description = "마감 설정 일", example = "25", required = true)
    @NotNull(message = "마감 설정 일은 필수입니다.")
    @Min(value = 1, message = "마감 설정 일은 1 이상이어야 합니다.")
    @Max(value = 31, message = "마감 설정 일은 31 이하이어야 합니다.")
    private Integer deadlineDay;

    @Schema(description = "마감 설정 시간 (HH:mm 포맷)", example = "18:00", required = true)
    @NotBlank(message = "마감 설정 시간은 필수입니다.")
    private String deadlineTime;

    @Schema(description = "노드 비즈니스 ID", example = "1", required = true)
    @NotNull(message = "노드 비즈니스 ID는 필수입니다.")
    private Long nodeBusinessId;

}
