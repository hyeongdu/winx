package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteCommand;

public interface NodeDeleteUseCase {
    void delete(NodeDeleteCommand command);
}
