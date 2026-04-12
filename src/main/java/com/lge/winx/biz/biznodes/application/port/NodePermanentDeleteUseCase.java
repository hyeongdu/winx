package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodePermanentDeleteCommand;

public interface NodePermanentDeleteUseCase {
    void permanentDelete(NodePermanentDeleteCommand command);
}
