package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureListApprovalInfoDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import java.util.List;

/**
 * Measure 목록에 대해 레벨상향 승인일·DROP 승인일을 일괄 조회하는 UseCase.
 * <p>
 * Measure DTO 목록(measureId, measureLevelCode)을 받아, 각 measure의 현재 레벨에 대한
 * level-up approval(to_level = measureLevelCode) 승인일과 해당 레벨에서 drop 승인된 날짜를 반환한다.
 * </p>
 */
public interface MeasureListApprovalInfoUseCase {

    /**
     * Measure 목록에 대한 승인 정보 조회.
     *
     * @param measures measureId, measureLevelCode를 가진 DTO 목록
     * @return measureId, measureLevelCode, levelApprovalDtm, dropApprovalDtm 목록 (입력 순서 유지)
     */
    List<MeasureListApprovalInfoDto> getApprovalInfo(List<NodeMeasureListItemDto> measures);
}
