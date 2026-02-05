package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;

public interface NodeCreateUseCase {
    NodeCreateResult create(NodeCreateCommand command);
}
