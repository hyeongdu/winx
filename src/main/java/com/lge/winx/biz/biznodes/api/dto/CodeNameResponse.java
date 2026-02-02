package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "코드/이름 응답")
public class CodeNameResponse {
    @Schema(description = "코드")
    private String code;
    @Schema(description = "이름")
    private String name;

    public CodeNameResponse(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
