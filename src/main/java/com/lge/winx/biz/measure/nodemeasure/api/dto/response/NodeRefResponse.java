package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Node reference (id/name)")
public class NodeRefResponse {

    @Schema(description = "Node ID", example = "101")
    private Long id;

    @Schema(description = "Node name", example = "Module A")
    private String name;
}
