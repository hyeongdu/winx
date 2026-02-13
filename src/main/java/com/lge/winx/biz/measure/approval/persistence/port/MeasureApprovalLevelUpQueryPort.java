package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import java.util.List;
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

    /**
     * 해당 measure + 요청구분에 대해 요청(REQUEST) 상태인 승인 건이 있는지 여부.
     * 이중 요청 방지 검증용 (레벨상향·권한이관·DROP 등 타입별).
     *
     * @param nodeMeasureId    node_measure.id
     * @param approvalTypeCode ComApprovalTypeCode (00:레벨상향, 01:DROP, 02:권한이관)
     * @return 존재 시 true
     */
    boolean existsRequestApprovalByMeasureIdAndApprovalTypeCode(Long nodeMeasureId, String approvalTypeCode);

    /**
     * 해당 measure + from 레벨 기준 기존 레벨상향(LEVEL_UP) 승인 요청 건수.
     * 재승인 요청 횟수(request_count) 설정용. 0 = 첫 요청, 1 = 첫 재요청, ...
     *
     * @param nodeMeasureId       node_measure.id
     * @param fromMeasureLevelCode measure_level_approval.from_measure_level_code
     * @return 기존 요청 건수
     */
    int countLevelUpApprovalRequestsByNodeMeasureIdAndFromLevel(Long nodeMeasureId, String fromMeasureLevelCode);

    /**
     * 승인 건의 모든 승인자 목록 (approval_order 오름차순). 승인 취소 시 순서/상태 판단용.
     */
    List<MeasureApprover> findApproversByMeasureApprovalIdOrderByApprovalOrderAsc(Long measureApprovalId);
}
