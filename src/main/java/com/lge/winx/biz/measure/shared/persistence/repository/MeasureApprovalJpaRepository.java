package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureApprovalJpaRepository extends JpaRepository<MeasureApproval, Long> {

    /**
     * 해당 measure에 대해 레벨상향(LEVEL_UP) 요청(REQUEST) 상태인 승인 건 존재 여부.
     * 이중 요청 방지용.
     */
    boolean existsByNodeMeasureIdAndApprovalTypeCodeAndApprovalStatusCode(
            Long nodeMeasureId, String approvalTypeCode, String approvalStatusCode);
}
