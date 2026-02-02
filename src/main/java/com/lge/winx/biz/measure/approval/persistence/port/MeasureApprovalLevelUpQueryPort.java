package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import java.util.Optional;

/**
 * 레벨 상향 승인 처리 시 조회용 Port.
 * measure_approval, measure_level_approval, measure_approver 조회.
 */
public interface MeasureApprovalLevelUpQueryPort {

    Optional<MeasureApproval> findApprovalById(Long measureApprovalId);

    Optional<MeasureLevelApproval> findLevelApprovalByMeasureApprovalId(Long measureApprovalId);

    /**
     * 현재 차례 승인자 1건 (REQUEST 상태 중 approval_order 최소)
     */
    Optional<MeasureApprover> findCurrentRequestApproverByMeasureApprovalId(Long measureApprovalId);

    /**
     * 해당 measure에 대해 레벨상향(LEVEL_UP) 요청(REQUEST) 상태인 승인 건이 있는지 여부.
     * 이중 요청 방지 검증용.
     */
    boolean existsRequestApprovalByMeasureId(Long nodeMeasureId);
}
