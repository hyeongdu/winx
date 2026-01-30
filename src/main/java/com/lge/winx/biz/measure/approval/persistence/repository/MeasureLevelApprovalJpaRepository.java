package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.persistence.entity.MeasureLevelApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureLevelApprovalJpaRepository extends JpaRepository<MeasureLevelApproval, Long> {
}
