package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "사업 생성 응답")
public class BusinessCreateResponse {

    @Schema(description = "사업 ID")
    private Long businessId;

    @Schema(description = "사업명")
    private String businessName;

    @Schema(description = "비노출 여부")
    private Boolean isHidden;

    @Schema(description = "사업 카드 이미지 URL")
    private String file;

    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;
}
