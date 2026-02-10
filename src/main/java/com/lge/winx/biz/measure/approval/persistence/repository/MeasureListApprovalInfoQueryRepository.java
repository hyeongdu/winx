package com.lge.winx.biz.measure.approval.persistence.repository;

import com.lge.winx.biz.measure.approval.persistence.dto.DropApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.LevelUpApprovalRowDto;
import com.lge.winx.biz.measure.approval.persistence.dto.MeasureLevelDto;
import java.util.List;

/**
 * Measure 목록용 레벨상향·DROP 승인일 일괄 조회 Repository.
 * <p>
 * 조회는 항상 「해당 measure + 해당 level」 조합 기준으로만 수행한다.
 * DTO에는 measureId, measureLevelCode가 담겨 있다.
 * </p>
 */
public interface MeasureListApprovalInfoQueryRepository {

    /**
     * 레벨상향 승인(approval_type_code=00, approval_status_code=01) 중
     * (node_measure_id, to_measure_level_code)가 주어진 DTO 목록의 measureId·measureLevelCode 조합과 일치하는 건만 조회.
     *
     * @param conditions measureId, measureLevelCode를 가진 DTO 목록 (해당 measure의 해당 레벨만)
     */
    List<LevelUpApprovalRowDto> findLevelUpApprovalByMeasureIdAndToMeasureLevelCode(
            List<MeasureLevelDto> conditions);

    /**
     * DROP 승인(approval_type_code=01, approval_status_code=01) 중
     * (node_measure_id, measure_level_code)가 주어진 DTO 목록의 measureId·measureLevelCode 조합과 일치하는 건만 조회.
     *
     * @param conditions measureId, measureLevelCode를 가진 DTO 목록 (해당 measure의 해당 레벨만)
     */
    List<DropApprovalRowDto> findDropApprovalByMeasureIdAndMeasureLevelCode(
            List<MeasureLevelDto> conditions);
}
