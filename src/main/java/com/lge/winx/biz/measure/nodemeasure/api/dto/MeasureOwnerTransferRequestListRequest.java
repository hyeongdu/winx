package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "이관 신청 요청 중 목록 조회 요청 (페이지네이션 없음)")
@ToString
public class MeasureOwnerTransferRequestListRequest {

    @NotNull(message = "nodeBusinessId는 필수값입니다.")
    @Schema(description = "사업(비즈니스) ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @Schema(description = "언어 (ko: 한글, en: 영문)", example = "ko")
    private String lang = "ko";
}
