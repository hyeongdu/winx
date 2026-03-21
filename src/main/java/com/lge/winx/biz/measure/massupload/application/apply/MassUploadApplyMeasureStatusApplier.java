package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Measure status를 레벨 규칙에 맞게 보정 (IL0 → Ready, IL4 미만 Completed → START 등).
 */
@Component
@RequiredArgsConstructor
public class MassUploadApplyMeasureStatusApplier {

    private final MeasureStatusPort measureStatusPort;

    /**
     * <ul>
     *   <li>IL0: Not Started(Ready)만 허용.</li>
     *   <li>IL4가 아니면 Completed는 허용하지 않고 START로 되돌림.</li>
     * </ul>
     */
    public void enforceMeasureStatusByLevel(NodeMeasure measure) {
        if (measure == null) {
            return;
        }
        String levelCode = measure.getMeasureLevelCode();
        String statusCode = measure.getMeasureStatusCode();

        if (MeasureLevelCode.IL0.getCode().equals(levelCode)) {
            if (!ComMeasureStatusCode.Ready.getCode().equals(statusCode)) {
                measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.Ready.getCode());
            }
            return;
        }
        if (!MeasureLevelCode.IL4.getCode().equals(levelCode) && ComMeasureStatusCode.COMPLETED.getCode().equals(statusCode)) {
            measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.START.getCode());
        }
    }
}
