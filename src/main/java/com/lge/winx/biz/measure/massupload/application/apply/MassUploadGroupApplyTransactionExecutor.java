package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Mass Upload — Measure 그룹 1건을 <b>독립 트랜잭션(REQUIRES_NEW)</b>으로 실행한다.
 * 한 그룹이 실패해도 해당 그룹만 롤백되고, 나머지 그룹·컨텍스트 준비 트랜잭션에 영향을 주지 않는다.
 */
@Component
@RequiredArgsConstructor
public class MassUploadGroupApplyTransactionExecutor {

    private final MassUploadMeasureGroupApplyCoordinator coordinator;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyExistingGroup(Long nodeBusinessId, String key, String trackingId,
                                   MeasureTaskPotentialDto dto, String updId, ApplyContext ctx,
                                   Map<String, Long> groupKeyToNodeMeasureId) {
        coordinator.applyExistingMeasureGroup(nodeBusinessId, key, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyNewGroup(Long nodeBusinessId, String key, MeasureTaskPotentialDto dto,
                              String updId, ApplyContext ctx,
                              Map<String, Long> groupKeyToNodeMeasureId,
                              Map<String, String> mappingCodeToTrackingId) {
        coordinator.applyNewMeasureGroup(nodeBusinessId, key, dto, updId, ctx, groupKeyToNodeMeasureId, mappingCodeToTrackingId);
    }
}
