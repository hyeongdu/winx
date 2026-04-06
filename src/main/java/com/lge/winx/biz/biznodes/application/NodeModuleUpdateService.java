package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeModuleUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeModuleUpdateUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeModuleUpdateService implements NodeModuleUpdateUseCase {

    private final NodeUpdateService nodeUpdateService;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_RENAME_NODE')")
    public NodeUpdateResult update(NodeModuleUpdateCommand command) {
        return nodeUpdateService.updateModuleWithMeasureTypes(command);
    }
}
