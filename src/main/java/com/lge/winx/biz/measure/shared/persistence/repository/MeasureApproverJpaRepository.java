package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureApproverJpaRepository extends JpaRepository<MeasureApprover, Long> {

    List<MeasureApprover> findByMeasureApprovalIdOrderByApprovalOrderAsc(Long measureApprovalId);

    List<MeasureApprover> findByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
            Long measureApprovalId, String approvalApproverStatusCode);

    /** REQUEST 상태 중 approval_order 최소인 현재 차례 승인자 1건 */
    Optional<MeasureApprover> findFirstByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
            Long measureApprovalId, String approvalApproverStatusCode);
}
