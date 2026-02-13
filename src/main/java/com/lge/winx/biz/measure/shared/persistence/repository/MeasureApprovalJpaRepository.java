package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.List;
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

    /**
     * 해당 measure에 대해 요청(REQUEST) 상태인 레벨상향 승인 건 1건 조회 (가장 최근 요청).
     * 각 measure의 단계에서 승인 요청이 있는지, 있다면 어떤 상태인지 조회용.
     */
    java.util.Optional<MeasureApproval> findFirstByNodeMeasureIdAndApprovalTypeCodeAndApprovalStatusCodeOrderByRequestDateDesc(
            Long nodeMeasureId, String approvalTypeCode, String approvalStatusCode);

    /**
     * 해당 measure의 레벨상향 승인 건 중 request_count가 가장 큰 1건 조회.
     * 재승인 횟수 기준 최신 시도 건의 상태 조회용. (없으면 empty)
     */
    java.util.Optional<MeasureApproval> findFirstByNodeMeasureIdAndApprovalTypeCodeOrderByRequestCountDesc(
            Long nodeMeasureId, String approvalTypeCode);

    /**
     * 해당 measure의 레벨상향 승인 건 목록 (이력 조회용).
     */
    List<MeasureApproval> findByNodeMeasureIdAndApprovalTypeCode(Long nodeMeasureId, String approvalTypeCode);

    /**
     * 해당 measure의 지정 타입 승인 건 중 가장 최근 요청일 기준 1건.
     * DROP 등 타입별 "가장 마지막에 요청한 건" 조회용.
     */
    java.util.Optional<MeasureApproval> findFirstByNodeMeasureIdAndApprovalTypeCodeOrderByRequestDateDesc(
            Long nodeMeasureId, String approvalTypeCode);
}
