package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;

public interface NodeTreeQueryUseCase {
    NodeTreeResponse getTree(Long businessId, Integer year);
}
