package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Collections;
import java.util.Map;

/**
 * Mass Upload 적용 단계 결과.
 * <p>신규 생성된 Measure의 mappingCode → trackingId 맵. 응답 applied.items에 trackingId 반영 시 사용.</p>
 * <p>그룹 응답의 DB PK(node_measure.id)는 Map 키(= 엑셀 그룹 키) → id.</p>
 */
@Getter
@Builder
public class MassUploadApplyResult {

    /** 신규 Measure: mappingCode → 생성된 trackingId */
    @Builder.Default
    private final Map<String, String> mappingCodeToTrackingId = Collections.emptyMap();

    /** 적용된 그룹: Map 키(tracking_id 또는 mapping code) → node_measure.id */
    @Builder.Default
    private final Map<String, Long> groupKeyToNodeMeasureId = Collections.emptyMap();
}
