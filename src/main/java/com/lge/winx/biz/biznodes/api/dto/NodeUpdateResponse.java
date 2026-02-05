package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Schema(description = "노드 수정 응답")
public class NodeUpdateResponse {

    @Schema(description = "노드 ID", example = "1")
    private final Long id;

    @Schema(description = "노드 타입", example = "module")
    private final String type;

    @Schema(description = "노드 이름", example = "Module A")
    private final String name;
}
