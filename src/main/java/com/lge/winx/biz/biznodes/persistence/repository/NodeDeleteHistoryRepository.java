package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeDeleteHistoryRepository extends JpaRepository<NodeDeleteHistory, Long> {
}
