package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;

public interface NodeStaffingContextQueryUseCase {
    NodeStaffingContextDto getContext(String nodeType, Long nodeId, String lang);
}
