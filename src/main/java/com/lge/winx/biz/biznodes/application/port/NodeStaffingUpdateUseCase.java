package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;

public interface NodeStaffingUpdateUseCase {
    void updateStaffing(NodeStaffingUpdateCommand command);
}
