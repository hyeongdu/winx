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

    /**
     * 대상 historyIds에 포함된 노드들의 하위 노드를 참조하는 미복구(is_rollback=false) history detail이 존재하는지 확인.
     * tableCode와 nodeRefId 조합으로 해당 노드들이 속한 미복구 history detail을 조회.
     */
    boolean existsUnrestoredChildHistoryDetails(List<String> nodeTableCodes, List<Long> nodeRefIds);

    void deleteHistoriesAndDetails(List<Long> historyIds);
}
