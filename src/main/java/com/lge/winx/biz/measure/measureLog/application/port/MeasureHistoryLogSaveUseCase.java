package com.lge.winx.biz.measure.measureLog.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

public interface MeasureHistoryLogSaveUseCase {
    void saveMeasureHistory(NodeMeasure measure, SaveNodeMeasureIl2Request request, String requesterId);

    void saveMeasureHistory(NodeMeasure measure, String currency, String requesterId);

    void saveSubmissionLog(NodeMeasure measure, Long submissionId, String requesterId);

    /**
     * IL2 마사업으로 Measure·Task·Potential 반영이 끝난 뒤, 해당 Measure에 IL2 단계의 UPDATE_INFO 이력이 아직 없을 때만
     * 스냅샷 1건을 적재한다(최초 IL2 정보 확정).
     */
    void saveMeasureHistoryIfFirstIl2MassUploadBaseline(NodeMeasure measure, String requesterId);
}
