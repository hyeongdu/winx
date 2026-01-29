package com.lge.winx.biz.biztree.application.port;

import com.lge.winx.biz.biztree.api.dto.NodeTreeDto;

public interface NodeTreeQueryUseCase {
    NodeTreeDto getTree(Long businessId);
}
