package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeDto;

public interface NodeTreeQueryUseCase {
    NodeTreeDto getTree(Long businessId);
}
