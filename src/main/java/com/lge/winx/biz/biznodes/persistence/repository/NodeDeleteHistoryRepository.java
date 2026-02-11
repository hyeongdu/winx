package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeDeleteHistoryRepository extends JpaRepository<NodeDeleteHistory, Long> {
    List<NodeDeleteHistory> findByIsRollbackFalseOrderByRegDtmDesc();

    List<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmBetweenOrderByRegDtmDesc(
            LocalDateTime start, LocalDateTime end);

    List<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmAfterOrderByRegDtmDesc(LocalDateTime start);

    List<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmBeforeOrderByRegDtmDesc(LocalDateTime end);

    Page<NodeDeleteHistory> findByIsRollbackFalseOrderByRegDtmDesc(Pageable pageable);

    Page<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmBetweenOrderByRegDtmDesc(
            LocalDateTime start, LocalDateTime end, Pageable pageable);

    Page<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmAfterOrderByRegDtmDesc(
            LocalDateTime start, Pageable pageable);

    Page<NodeDeleteHistory> findByIsRollbackFalseAndRegDtmBeforeOrderByRegDtmDesc(
            LocalDateTime end, Pageable pageable);
}
