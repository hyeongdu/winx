package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NodeMoveRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @NotNull
    @Schema(description = "이동할 노드 타입", example = "module")
    private String nodeType;

    @NotNull
    @Schema(description = "이동할 노드 ID", example = "10")
    private Long nodeId;

    @NotNull
    @Schema(description = "이동 대상 부모 타입", example = "folder")
    private String toParentType;

    @NotNull
    @Schema(description = "이동 대상 부모 ID", example = "3")
    private Long toParentId;
}
