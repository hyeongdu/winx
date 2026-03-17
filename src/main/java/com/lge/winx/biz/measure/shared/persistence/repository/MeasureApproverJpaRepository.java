package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * MeasureApprover(measure_approver) JPA Repository.
 * 승인 건별 승인자/실제승인자·순서·상태·코멘트 조회에 사용.
 */
@Repository
public interface MeasureApproverJpaRepository extends JpaRepository<MeasureApprover, Long> {

    List<MeasureApprover> findByMeasureApprovalIdOrderByApprovalOrderAsc(Long measureApprovalId);

    List<MeasureApprover> findByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
            Long measureApprovalId, String approvalApproverStatusCode);

    /** REQUEST 상태 중 approval_order 최소인 현재 차례 승인자 1건 */
    Optional<MeasureApprover> findFirstByMeasureApprovalIdAndApprovalApproverStatusCodeOrderByApprovalOrderAsc(
            Long measureApprovalId, String approvalApproverStatusCode);

    /** 여러 승인 건에 대해 REQUEST 상태 승인자 목록 (목록 화면용, approval_order 순) */
    List<MeasureApprover> findByMeasureApprovalIdInAndApprovalApproverStatusCodeOrderByMeasureApprovalIdAscApprovalOrderAsc(
            List<Long> measureApprovalIds, String approvalApproverStatusCode);

    /**
     * 여러 승인 건에 대해, REQUEST 상태이면서 approval_order가 최대인 승인자 1건씩만 조회.
     * (같은 approval 내 순차 승인에서 "현재 차례" 승인자만 필요할 때 사용)
     */
    @Query(value = "SELECT a.* FROM measure_approver a "
            + "INNER JOIN (SELECT measure_approval_id, MAX(approval_order) AS max_order FROM measure_approver "
            + "WHERE measure_approval_id IN (:approvalIds) AND approval_approver_status_code = :statusCode "
            + "GROUP BY measure_approval_id) b "
            + "ON a.measure_approval_id = b.measure_approval_id AND a.approval_order = b.max_order "
            + "WHERE a.approval_approver_status_code = :statusCode AND a.measure_approval_id IN (:approvalIds)",
            nativeQuery = true)
    List<MeasureApprover> findCurrentRequestApproversByMeasureApprovalIdIn(
            @Param("approvalIds") List<Long> approvalIds, @Param("statusCode") String statusCode);

    /** 여러 승인 건에 대한 모든 승인자 (목록 화면에서 최종 승인자/코멘트 조회용) */
    List<MeasureApprover> findByMeasureApprovalIdIn(List<Long> measureApprovalIds);
}
