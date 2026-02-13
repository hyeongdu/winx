package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureDropApprovalStatusDto;

/**
 * 해당 measure에 대한 DROP 승인 요청 상태 조회 UseCase.
 * <p>
 * 1) 요청(REQUEST) 중인 건이 있으면 그 건의 measureApprovalId, approvalStatusCode 반환.
 * 2) 없으면 가장 마지막에 요청한 승인 건의 approvalStatusCode 반환.
 * </p>
 */
public interface MeasureDropApprovalStatusQueryUseCase {

    /**
     * 해당 measure의 DROP 승인 상태 조회.
     *
     * @param nodeMeasureId node_measure.id
     * @return nodeMeasureId, measureApprovalId(없으면 null), approvalStatusCode(없으면 null)
     */
    MeasureDropApprovalStatusDto getStatus(Long nodeMeasureId);
}
