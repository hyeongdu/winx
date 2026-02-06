package com.lge.winx.biz.biznodes.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "노드 수정 요청")
public class NodeUpdateRequest {

    @NotBlank
    @Schema(description = "노드 타입(module/workstream/project/initiative)", example = "module")
    private String type;

    @NotNull
    @Schema(description = "사업 ID", example = "1")
    private Long businessId;

    @NotBlank
    @Schema(description = "노드 이름", example = "Module A")
    private String name;
}
