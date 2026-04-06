package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeModuleUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;

public interface NodeModuleUpdateUseCase {

    NodeUpdateResult update(NodeModuleUpdateCommand command);
}
