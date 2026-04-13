package com.lge.winx.biz.biznodes.persistence.port;

import java.util.List;

public interface NodePermanentDeleteCommandPort {
    void deleteHistoriesAndDetails(List<Long> historyIds);
}
