package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureApprovalHistoryJpaRepository extends JpaRepository<MeasureApprovalHistory, Long> {

    /**
     * 승인 건 ID 목록으로 이력 목록 조회 (reg_dtm 순).
     * 해당 measure·레벨의 approval 이력 전체 조회용.
     */
    List<MeasureApprovalHistory> findByMeasureApprovalIdInOrderByRegDtmAsc(List<Long> measureApprovalIds);
}
