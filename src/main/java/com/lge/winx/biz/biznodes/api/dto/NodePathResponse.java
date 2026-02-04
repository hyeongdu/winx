package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "노드 경로")
public class NodePathResponse {
    @Schema(description = "사업")
    private NodePathItemResponse business;
    @Schema(description = "폴더")
    private NodePathItemResponse folder;
    @Schema(description = "모듈")
    private NodePathItemResponse module;
    @Schema(description = "워크스트림")
    private NodePathItemResponse workstream;
    @Schema(description = "프로젝트")
    private NodePathItemResponse project;
    @Schema(description = "이니셔티브")
    private NodePathItemResponse initiative;
    @Schema(description = "메저")
    private NodePathItemResponse measure;
}
