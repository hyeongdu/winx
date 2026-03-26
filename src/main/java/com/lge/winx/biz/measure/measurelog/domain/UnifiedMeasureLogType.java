package com.lge.winx.biz.measure.measurelog.domain;

import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UnifiedMeasureLogType {
    MEASURE_CREATE(ComMeasureLogTypeCode.MEASURE_CREATE, ComMeasureLogTargetCode.MEASURE, MeasureLogVersionPolicy.NONE),
    MEASURE_UPDATE_INFO(ComMeasureLogTypeCode.MEASURE_UPDATE_INFO, ComMeasureLogTargetCode.MEASURE, MeasureLogVersionPolicy.CONDITIONAL),
    MEASURE_CHANGE_STATUS(ComMeasureLogTypeCode.MEASURE_CHANGE_STATUS, ComMeasureLogTargetCode.MEASURE, MeasureLogVersionPolicy.NONE),
    LEVEL_CHANGED(ComMeasureLogTypeCode.LEVEL_CHANGED, ComMeasureLogTargetCode.MEASURE, MeasureLogVersionPolicy.NONE),
    MEASURE_INFO_CREATE(ComMeasureLogTypeCode.MEASURE_INFO_CREATE, ComMeasureLogTargetCode.MEASURE, MeasureLogVersionPolicy.V0_ONLY);

    private final ComMeasureLogTypeCode typeCode;
    private final ComMeasureLogTargetCode targetCode;
    private final MeasureLogVersionPolicy versionPolicy;
}
