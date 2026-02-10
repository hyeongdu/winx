package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureListApprovalInfoDto;
import com.lge.winx.biz.measure.approval.persistence.dto.MeasureLevelDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import java.util.List;

/**
 * Measure 목록에 대한 레벨상향·DROP 승인일 일괄 조회 Port.
 */
public interface MeasureListApprovalInfoQueryPort {

    /**
     * 조회 조건(conditions)으로 승인일을 조회한 뒤, measures 순서대로 결과 DTO 목록을 조립해 반환.
     *
     * @param conditions measureId, measureLevelCode 조회 조건 목록 (Application에서 추출·중복 제거된 값)
     * @param measures    결과 순서의 기준이 되는 Measure 목록 (입력 순서 유지)
     * @return measureId, measureLevelCode, levelApprovalDtm, dropApprovalDtm 목록 (measures 순서)
     */
    List<MeasureListApprovalInfoDto> getApprovalInfo(
            List<MeasureLevelDto> conditions, List<NodeMeasureListItemDto> measures);
}
