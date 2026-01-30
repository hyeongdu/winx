package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "셀렉트 옵션 응답")
public class NodeSelectOptionResponse {
    @Schema(description = "옵션 ID")
    private Long id;
    @Schema(description = "옵션 이름")
    private String name;

    public NodeSelectOptionResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }
}
