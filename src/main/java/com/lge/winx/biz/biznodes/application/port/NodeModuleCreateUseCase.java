package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateModuleCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;

public interface NodeModuleCreateUseCase {

    NodeCreateResult create(NodeCreateModuleCommand command);
}
