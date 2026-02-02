package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "노드 경로 항목")
public class NodePathItemResponse {
    @Schema(description = "노드 ID")
    private Long id;
    @Schema(description = "노드명")
    private String name;

    public NodePathItemResponse(Long id, String name) {
        this.id = id;
        this.name = name;
    }
}
