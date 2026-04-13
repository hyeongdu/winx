package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NodeDeleteHistoryDetailRepository extends JpaRepository<NodeDeleteHistoryDetail, Long> {
    List<NodeDeleteHistoryDetail> findByNodeDeleteHistoryId(Long nodeDeleteHistoryId);

    List<NodeDeleteHistoryDetail> findByNodeDeleteHistoryIdIn(List<Long> nodeDeleteHistoryIds);

    @Query("""
            select d.nodeDeleteHistoryId
            from NodeDeleteHistoryDetail d, NodeDeleteHistory h
            where d.nodeDeleteHistoryId = h.id
              and h.isRollback = false
              and d.nodeDeleteTableCode = :nodeDeleteTableCode
              and d.nodeRefId = :nodeRefId
            order by h.regDtm desc, h.id desc
            """)
    List<Long> findActiveHistoryIdsByNode(@Param("nodeDeleteTableCode") String nodeDeleteTableCode,
            @Param("nodeRefId") Long nodeRefId);

    @Modifying
    void deleteByNodeDeleteHistoryIdIn(List<Long> nodeDeleteHistoryIds);
}
