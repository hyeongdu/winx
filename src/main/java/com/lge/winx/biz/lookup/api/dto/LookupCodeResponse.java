package com.lge.winx.biz.lookup.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lookup 코드 Response")
public class LookupCodeResponse {

    @Schema(description = "코드")
    private String code;

    @Schema(description = "명칭 (lang 파라미터에 따라 한글 또는 영문)")
    private String name;
}
