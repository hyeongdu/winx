package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.application.port.NodeSelectQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.NodeSelectQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeSelectQueryService implements NodeSelectQueryUseCase {

    private final NodeSelectQueryPort nodeSelectQueryPort;

    @Override
    public List<NodeSelectOptionResponse> getModules(Long businessId) {
        List<Long> folderIds = nodeSelectQueryPort.findFoldersByBusinessId(businessId).stream()
                .map(f -> f.getId())
                .toList();
        Map<Long, NodeSelectOptionResponse> modulesById = new HashMap<>();
        nodeSelectQueryPort.findModulesByBusinessId(businessId).forEach(
                m -> modulesById.put(m.getId(), new NodeSelectOptionResponse(m.getId(), m.getName())));
        nodeSelectQueryPort.findModulesByFolderIds(folderIds).forEach(
                m -> modulesById.put(m.getId(), new NodeSelectOptionResponse(m.getId(), m.getName())));
        return modulesById.values().stream()
                .toList();
    }

    @Override
    public List<NodeSelectOptionResponse> getWorkstreams(Long moduleId) {
        return nodeSelectQueryPort.findWorkstreamsByModuleId(moduleId).stream()
                .map(w -> new NodeSelectOptionResponse(w.getId(), w.getName()))
                .toList();
    }

    @Override
    public List<NodeSelectOptionResponse> getProjects(Long workstreamId) {
        return nodeSelectQueryPort.findProjectsByWorkstreamId(workstreamId).stream()
                .map(p -> new NodeSelectOptionResponse(p.getId(), p.getName()))
                .toList();
    }

    @Override
    public List<NodeSelectOptionResponse> getInitiatives(Long workstreamId, Long projectId) {
        boolean hasWorkstream = workstreamId != null;
        boolean hasProject = projectId != null;

        if (!hasWorkstream && !hasProject) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "workstreamId or projectId is required.");
        }
        if (hasWorkstream && hasProject) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Provide only one of workstreamId or projectId.");
        }

        if (hasProject) {
            return nodeSelectQueryPort.findInitiativesByProjectId(projectId).stream()
                    .map(i -> new NodeSelectOptionResponse(i.getId(), i.getName()))
                    .toList();
        }

        return nodeSelectQueryPort.findInitiativesByWorkstreamId(workstreamId).stream()
                .map(i -> new NodeSelectOptionResponse(i.getId(), i.getName()))
                .toList();
    }

}
