package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;

public interface NodeMoveUseCase {
    void move(NodeMoveCommand command);
}
