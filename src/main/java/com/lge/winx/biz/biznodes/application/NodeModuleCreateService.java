package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateModuleCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeModuleCreateUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeModuleCreateService implements NodeModuleCreateUseCase {

    private final NodeCreateService nodeCreateService;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_CREATE')")
    public NodeCreateResult create(NodeCreateModuleCommand command) {
        return nodeCreateService.createModuleWithMeasureTypes(command);
    }
}
