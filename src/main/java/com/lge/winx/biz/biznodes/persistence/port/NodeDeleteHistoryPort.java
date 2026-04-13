package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import java.util.List;
import java.util.Optional;

public interface NodeDeleteHistoryPort {
    NodeDeleteHistory saveHistory(NodeDeleteHistory history);

    List<NodeDeleteHistoryDetail> saveDetails(List<NodeDeleteHistoryDetail> details);

    Optional<NodeDeleteHistory> findHistoryById(Long historyId);

    List<NodeDeleteHistoryDetail> findDetailsByHistoryId(Long historyId);

    Optional<Long> findActiveHistoryId(String nodeDeleteTableCode, Long nodeRefId);

    List<NodeDeleteHistory> findHistoriesByIds(List<Long> historyIds);
}
