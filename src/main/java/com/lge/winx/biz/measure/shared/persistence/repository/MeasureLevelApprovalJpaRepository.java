package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureLevelApprovalJpaRepository extends JpaRepository<MeasureLevelApproval, Long> {

    Optional<MeasureLevelApproval> findByMeasureApprovalId(Long measureApprovalId);

    /**
     * measure_approval_id 목록으로 레벨 상향 승인 상세 목록 조회.
     */
    List<MeasureLevelApproval> findByMeasureApprovalIdIn(List<Long> measureApprovalIds);

    /**
     * from_measure_level_code와 measure_approval_id 목록으로 레벨 상향 승인 상세 조회.
     * 해당 measure·레벨의 승인 이력 조회용.
     */
    List<MeasureLevelApproval> findByFromMeasureLevelCodeAndMeasureApprovalIdIn(String fromMeasureLevelCode,
                                                                                List<Long> measureApprovalIds);
}
