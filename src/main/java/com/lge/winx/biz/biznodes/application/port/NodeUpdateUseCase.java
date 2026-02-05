package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;

public interface NodeUpdateUseCase {
    NodeUpdateResult update(NodeUpdateCommand command);
}
