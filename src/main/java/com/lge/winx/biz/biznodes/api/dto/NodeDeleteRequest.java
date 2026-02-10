package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NodeDeleteRequest {

    @NotNull
    @Schema(description = "노드 타입", example = "module")
    private String type;

    @NotNull
    @Schema(description = "노드 ID", example = "1")
    private Long id;

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;
}
