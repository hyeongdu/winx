package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Schema(description = "노드 생성 응답")
public class NodeCreateResponse {

    @Schema(description = "생성된 노드 ID")
    private final Long id;

    @Schema(description = "노드 타입")
    private final String type;

    @Schema(description = "노드 이름")
    private final String name;
}
