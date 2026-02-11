package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistorySearchCommand;
import com.lge.winx.shared.paging.PageRes;
import java.util.List;

public interface NodeDeleteHistoryQueryUseCase {
    PageRes<List<NodeDeleteHistoryItemDto>> search(NodeDeleteHistorySearchCommand command);
}
