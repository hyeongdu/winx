package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureLevelApprovalJpaRepository extends JpaRepository<MeasureLevelApproval, Long> {

    Optional<MeasureLevelApproval> findByMeasureApprovalId(Long measureApprovalId);
}
