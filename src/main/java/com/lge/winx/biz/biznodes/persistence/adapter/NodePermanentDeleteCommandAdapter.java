package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteCommandPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryDetailRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodePermanentDeleteCommandAdapter implements NodePermanentDeleteCommandPort {

    private final NodeDeleteHistoryRepository nodeDeleteHistoryRepository;
    private final NodeDeleteHistoryDetailRepository nodeDeleteHistoryDetailRepository;

    @Override
    public void deleteHistoriesAndDetails(List<Long> historyIds) {
        if (historyIds == null || historyIds.isEmpty()) {
            return;
        }
        nodeDeleteHistoryDetailRepository.deleteByNodeDeleteHistoryIdIn(historyIds);
        nodeDeleteHistoryDetailRepository.flush();
        nodeDeleteHistoryRepository.deleteAllByIdInBatch(historyIds);
    }
}
