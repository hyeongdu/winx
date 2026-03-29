package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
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
 *
 * <p>트리 노드(Workstream/Project/Initiative) 생성도 동일하게 REQUIRES_NEW로 즉시 커밋한다.
 * prepareTreeAndMeasures 는 외부 Apply TX 안에서 실행되므로, 노드를 그 TX에 묶어 두면
 * 각 그룹의 REQUIRES_NEW TX가 FK를 인식하지 못해 measure INSERT가 실패한다.</p>
 */
@Component
@RequiredArgsConstructor
public class MassUploadGroupApplyTransactionExecutor {

    private final MassUploadMeasureGroupApplyCoordinator coordinator;
    private final NodeCreateUseCase nodeCreateUseCase;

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

    /**
     * 트리 노드(Workstream/Project/Initiative)를 <b>즉시 커밋(REQUIRES_NEW)</b>으로 생성한다.
     * prepareTreeAndMeasures 가 외부 Apply TX 안에서 실행될 때 노드를 같은 TX에 묶어 두면,
     * 이후 각 그룹의 REQUIRES_NEW TX에서 FK 제약을 인식하지 못해 measure INSERT가 실패한다.
     * REQUIRES_NEW로 즉시 커밋함으로써 그룹 apply TX가 노드를 정상 참조할 수 있게 한다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NodeCreateResult createNodeInNewTransaction(NodeCreateCommand command) {
        return nodeCreateUseCase.create(command);
    }
}
