package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeDto;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Biz Nodes", description = "비즈니스 노드 관리/조회 API")
@RestController
@RequestMapping("/v2/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeTreeQueryUseCase nodeTreeQueryUseCase;

    /*
     * GET /v2/nodes/tree?businessId={id}
     * 특정 사업의 노드 트리 조회
     */
    @Operation(summary = "노드 트리 조회", description = "특정 사업의 노드 트리를 조회합니다.")
    @GetMapping("/tree")
    public BaseResDto<NodeTreeDto> getNodeTree(
            @Parameter(description = "사업 ID", example = "1")
            @RequestParam Long businessId) {
        return BaseResDto.success(nodeTreeQueryUseCase.getTree(businessId));
    }
}
