package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Mass Upload — Measure 그룹 1건을 <b>독립 트랜잭션(REQUIRES_NEW)</b>으로 실행한다.
 * 한 그룹이 실패해도 해당 그룹만 롤백되고, 나머지 그룹·컨텍스트 준비 트랜잭션에 영향을 주지 않는다.
 *
 * <p>트리 노드(Workstream/Project/Initiative) 생성도 REQUIRES_NEW로 즉시 커밋한다.
 * prepareTreeAndMeasures 는 외부 Apply TX 안에서 실행되므로, 노드를 그 TX에 묶어 두면
 * 이후 각 그룹의 REQUIRES_NEW TX가 FK를 인식하지 못해 measure INSERT가 실패한다.
 * 생성 후 재조회도 같은 REQUIRES_NEW 안에서 수행해야 한다 — 커밋 전에 외부 TX로 돌아가면
 * REPEATABLE_READ 격리 수준 때문에 외부 TX가 새로 커밋된 행을 읽지 못한다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadGroupApplyTransactionExecutor {

    private final MassUploadMeasureGroupApplyCoordinator coordinator;
    private final NodeCreateUseCase nodeCreateUseCase;
    private final NodeTreeQueryPort nodeTreeQueryPort;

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
     * Workstream 노드를 생성하고 즉시 재조회해 반환한다 (REQUIRES_NEW — 즉시 커밋).
     * 생성과 재조회를 같은 TX 안에서 수행해야 커밋된 결과를 확실히 읽을 수 있다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NodeWorkstream createWorkstream(NodeCreateCommand cmd, Long moduleId) {
        Long id = nodeCreateUseCase.create(cmd).getId();
        return nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(moduleId)).stream()
                .filter(w -> w.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> {
                    log.error("[MassUpload] Workstream not found after create: id={}", id);
                    return new CustomApiException(BaseErrorCode.ETC_ERROR, "Workstream not found after create: id=" + id);
                });
    }

    /**
     * Project 노드를 생성하고 즉시 재조회해 반환한다 (REQUIRES_NEW — 즉시 커밋).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NodeProject createProject(NodeCreateCommand cmd, Long workstreamId) {
        Long id = nodeCreateUseCase.create(cmd).getId();
        return nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(workstreamId)).stream()
                .filter(p -> p.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> {
                    log.error("[MassUpload] Project not found after create: id={}", id);
                    return new CustomApiException(BaseErrorCode.ETC_ERROR, "Project not found after create: id=" + id);
                });
    }

    /**
     * Initiative 노드를 생성하고 즉시 재조회해 반환한다 (REQUIRES_NEW — 즉시 커밋).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NodeInitiative createInitiative(NodeCreateCommand cmd, Long nodeBusinessId) {
        Long id = nodeCreateUseCase.create(cmd).getId();
        return nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId).stream()
                .filter(i -> i.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> {
                    log.error("[MassUpload] Initiative not found after create: id={}", id);
                    return new CustomApiException(BaseErrorCode.ETC_ERROR, "Initiative not found after create: id=" + id);
                });
    }
}
