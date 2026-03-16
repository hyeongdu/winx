package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@Schema(description = "사업 생성 요청")
public class BusinessCreateRequest {

    @NotBlank
    @Size(max = 200)
    @Schema(description = "사업명", example = "Business 05")
    private String businessName;

    @NotNull
    @Schema(description = "비노출 여부", example = "false")
    private Boolean isHidden;
}
