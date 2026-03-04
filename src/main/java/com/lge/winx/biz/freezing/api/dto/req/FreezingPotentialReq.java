package com.lge.winx.biz.freezing.api.dto.req;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FreezingPotentialReq {

    @Schema(description = "설정 연도", example = "2025")
    @NotNull(message = "설정 연도는 필수입니다.")
    private Integer year;

    @Schema(description = "설정 월", example = "11")
    @NotNull(message = "설정 월은 필수입니다.")
    private Integer month;

    @Schema(description = "노드 비즈니스 ID", example = "1")
    @NotNull(message = "노드 비즈니스 ID는 필수입니다.")
    private Long nodeBusinessId;

}
