package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * IL0 — Measure 그룹 적용기.
 * <p>제품 정책상 IL0는 Measure Upload 시트만 Mass Upload 대상이고, Task/Potential 시트는 적용하지 않는다.
 * Measure 시트 반영은 코디네이터가 선행한다. 시트에 Task/Potential 행이 붙어 있어도 무시하며, 디버그 로그로 건수만 남긴다.</p>
 */
@Slf4j
@Component
public class MassUploadIl0MeasureGroupApplyProcessor implements MassUploadMeasureLevelGroupApplyProcessor {

    @Override
    public String supportedLevelCode() {
        return MeasureLevelCode.IL0.getCode();
    }

    @Override
    public void applyForExistingMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                        MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                        Map<String, Long> groupKeyToNodeMeasureId, NodeMeasure before) {
        logSkipTaskPotential("existing", mapKey, trackingId, dto);
    }

    @Override
    public void applyAfterNewMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                     NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId) {
        // 등록 경로에서 Measure 본문은 코디네이터가 이미 create 완료 — 여기서는 Task/Potential 없음만 명시
        logSkipTaskPotential("afterCreate", mapKey, trackingId, dto);
    }

    /** Task/Potential 시트가 있어도 IL0에서는 적용하지 않음을 한눈에 보이게 남김 */
    private void logSkipTaskPotential(String phase, String mapKey, String trackingId, MeasureTaskPotentialDto dto) {
        log.debug("[MassUpload] IL0: Task/Potential skipped ({}) | key={} trackingId={} taskRows={} potentialRows={}",
                phase, mapKey, trackingId,
                dto.getTaskRows() != null ? dto.getTaskRows().size() : 0,
                dto.getPotentialRows() != null ? dto.getPotentialRows().size() : 0);
    }
}
