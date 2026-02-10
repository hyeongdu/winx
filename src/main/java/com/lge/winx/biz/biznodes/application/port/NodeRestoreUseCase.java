package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;

public interface NodeRestoreUseCase {
    void restore(NodeRestoreCommand command);
}
