package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import java.util.List;

public interface NodeSelectQueryUseCase {
    List<NodeSelectOptionResponse> getModules(Long businessId);

    List<NodeSelectOptionResponse> getWorkstreams(Long moduleId);

    List<NodeSelectOptionResponse> getProjects(Long workstreamId);

    List<NodeSelectOptionResponse> getInitiatives(Long workstreamId, Long projectId);
}
