package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "사업 카드 응답")
public class BusinessCardResponse {

    @Schema(description = "사업 ID")
    private Long businessId;

    @Schema(description = "사업명")
    private String businessName;

    @Schema(description = "설명")
    private String description;

    @Schema(description = "비노출 여부")
    private Boolean isHidden;

    @Schema(description = "내 사업 여부")
    private Boolean isMyBusiness;

    @Schema(description = "해당 사업의 PMO 여부")
    private Boolean isPmo;

    @Schema(description = "전역 Admin 여부")
    private Boolean isAdmin;

    @Schema(description = "사업 카드 이미지 URL")
    private String file;

    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;

    @Schema(description = "수정 일시")
    private LocalDateTime updDtm;
}
