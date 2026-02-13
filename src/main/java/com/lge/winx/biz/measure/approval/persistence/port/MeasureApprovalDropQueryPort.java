package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.Optional;

/**
 * DROP 승인 조회 Port.
 * 해당 measure에 대한 DROP 타입 승인 건 조회 (요청 중 건 / 최신 건).
 */
public interface MeasureApprovalDropQueryPort {

    /**
     * 해당 measure에 대해 DROP 타입·요청(REQUEST) 상태인 승인 건 1건.
     * 없으면 empty.
     */
    Optional<MeasureApproval> findRequestDropApprovalByNodeMeasureId(Long nodeMeasureId);

    /**
     * 해당 measure에 대한 DROP 타입 승인 건 중 가장 마지막에 요청한 1건 (request_date 내림).
     * 없으면 empty.
     */
    Optional<MeasureApproval> findLatestDropApprovalByNodeMeasureId(Long nodeMeasureId);
}
