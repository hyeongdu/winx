package com.lge.winx.biz.biztree.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import com.lge.winx.biz.biztree.application.port.NodeTreeQueryUseCase;
import com.lge.winx.biz.biztree.api.dto.NodeTreeDto;
import com.lge.winx.shared.res.BaseResDto;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/v2/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeTreeQueryUseCase nodeTreeQueryUseCase;

    /*
     * GET /v2/nodes/tree?businessId={id}
     * 특정 사업부의 노드 트리 조회
     */
    @GetMapping("/tree")
    public BaseResDto<NodeTreeDto> getNodeTree(@RequestParam Long businessId) {
        return BaseResDto.success(nodeTreeQueryUseCase.getTree(businessId));
    }
}
