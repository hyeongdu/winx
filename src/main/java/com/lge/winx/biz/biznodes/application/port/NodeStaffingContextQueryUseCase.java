package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;

public interface NodeStaffingContextQueryUseCase {
    NodeStaffingContextResponse getContext(String nodeType, Long nodeId, String lang);
}
