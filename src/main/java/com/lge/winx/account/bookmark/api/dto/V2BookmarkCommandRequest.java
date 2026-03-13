package com.lge.winx.account.bookmark.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "즐겨찾기 등록/해제 요청")
public class V2BookmarkCommandRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @NotBlank
    @Schema(description = "메뉴 코드", example = "05", requiredMode = Schema.RequiredMode.REQUIRED)
    private String menuCode;
}
