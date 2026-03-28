package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

import java.util.Map;

/**
 * Mass Upload — DB {@code measure_level_code} 한 단계(IL0 / IL1 / IL2)에 대응하는 <b>그룹 적용기</b>.
 * <p>코디네이터({@link MassUploadMeasureGroupApplyCoordinator})가 수정/등록 경로를 나눈 뒤,
 * 이 인터페이스 구현체 중 하나에만 위임한다.</p>
 * <p><b>수정</b>: {@link #applyForExistingMeasure} — 코디네이터가 Measure 시트 동기화 후 호출. Task/Potential만(IL0는 로그만).</p>
 * <p><b>등록</b>: {@link #applyAfterNewMeasure} — CREATE·시트 동기화·재조회 후 Task/Potential만(IL0는 스킵 로그).</p>
 */
public interface MassUploadMeasureLevelGroupApplyProcessor {

    /**
     * 이 빈이 담당하는 레벨. {@link com.lge.winx.common.enums.MeasureLevelCode#getCode()} 와 동일한 문자열이어야 한다.
     */
    String supportedLevelCode();

    /**
     * 기등록 Measure 한 건: 레벨별 Measure 시트 반영({@link MassUploadIl0MeasureSheetUpdateApplier} /
     * {@link MassUploadIl1Il2MeasureSheetUpdateApplier}) 후, 이 레벨이면 Task/Potential 시트도 반영한다(IL0는 Measure만).
     *
     * @param mapKey                 파서 map의 entry key(tracking 또는 mapping code) — 응답용 {@code groupKeyToNodeMeasureId} 키
     * @param groupKeyToNodeMeasureId 적용 후 {@code node_measure.id} 를 채울 맵(비null이면 put)
     */
    /**
     * @param before 시트 반영 전 DB 스냅샷 — IL2에서 변경 감지 이력 기록에 사용
     */
    void applyForExistingMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                                 MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                 Map<String, Long> groupKeyToNodeMeasureId, NodeMeasure before);

    /**
     * 신규 Measure: 코디네이터가 CREATE와 재조회까지 마친 {@link NodeMeasure} 를 넘긴다.
     * IL1/IL2는 Task를 먼저, Potential을 나중에 적용한다.
     */
    void applyAfterNewMeasure(Long nodeBusinessId, String mapKey, String trackingId,
                              NodeMeasure measure, MeasureTaskPotentialDto dto, ApplyContext ctx, String updId);
}
