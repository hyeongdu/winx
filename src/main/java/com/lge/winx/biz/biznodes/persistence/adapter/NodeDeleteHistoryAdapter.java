package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryDetailRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeDeleteHistoryRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeDeleteHistoryAdapter implements NodeDeleteHistoryPort {

    private final NodeDeleteHistoryRepository nodeDeleteHistoryRepository;
    private final NodeDeleteHistoryDetailRepository nodeDeleteHistoryDetailRepository;

    @Override
    public NodeDeleteHistory saveHistory(NodeDeleteHistory history) {
        return nodeDeleteHistoryRepository.save(history);
    }

    @Override
    public List<NodeDeleteHistoryDetail> saveDetails(List<NodeDeleteHistoryDetail> details) {
        return nodeDeleteHistoryDetailRepository.saveAll(details);
    }

    @Override
    public Optional<NodeDeleteHistory> findHistoryById(Long historyId) {
        return nodeDeleteHistoryRepository.findById(historyId);
    }

    @Override
    public List<NodeDeleteHistoryDetail> findDetailsByHistoryId(Long historyId) {
        return nodeDeleteHistoryDetailRepository.findByNodeDeleteHistoryId(historyId);
    }

    @Override
    public Optional<Long> findActiveHistoryId(String nodeDeleteTableCode, Long nodeRefId) {
        return nodeDeleteHistoryDetailRepository.findActiveHistoryIdsByNode(nodeDeleteTableCode, nodeRefId).stream()
                .findFirst();
    }

    @Override
    public List<NodeDeleteHistory> findHistoriesByIds(List<Long> historyIds) {
        return nodeDeleteHistoryRepository.findAllById(historyIds);
    }

    @Override
    public boolean existsUnrestoredChildHistoryDetails(List<String> nodeTableCodes, List<Long> nodeRefIds) {
        if (nodeTableCodes == null || nodeTableCodes.isEmpty()
                || nodeRefIds == null || nodeRefIds.isEmpty()) {
            return false;
        }
        return nodeDeleteHistoryDetailRepository.existsByIsRollbackFalseAndNodeIn(nodeTableCodes, nodeRefIds);
    }

    @Override
    public void deleteHistoriesAndDetails(List<Long> historyIds) {
        if (historyIds == null || historyIds.isEmpty()) {
            return;
        }
        nodeDeleteHistoryDetailRepository.deleteByNodeDeleteHistoryIdIn(historyIds);
        nodeDeleteHistoryRepository.deleteAllByIdInBatch(historyIds);
    }
}
