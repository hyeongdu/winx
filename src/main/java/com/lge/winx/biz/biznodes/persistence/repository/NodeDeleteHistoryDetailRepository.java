package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeDeleteHistoryDetailRepository extends JpaRepository<NodeDeleteHistoryDetail, Long> {
    List<NodeDeleteHistoryDetail> findByNodeDeleteHistoryId(Long nodeDeleteHistoryId);

    List<NodeDeleteHistoryDetail> findByNodeDeleteHistoryIdIn(List<Long> nodeDeleteHistoryIds);

    long countByNodeDeleteHistoryId(Long nodeDeleteHistoryId);
}
