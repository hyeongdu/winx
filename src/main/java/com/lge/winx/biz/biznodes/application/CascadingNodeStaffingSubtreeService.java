package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 상위 노드 staffing을 서브트리(하위 계층)에 맞춘다. 계층(엔티티 타입)마다 벌크 UPDATE 1회씩 수행한다.
 * 변경된 필드만 전파하며, 변경되지 않은 필드는 하위 노드의 기존 값을 유지한다.
 * 정책 변경 시 {@link NodeStaffingSubtreeUseCase}의 다른 구현으로 교체하면 된다.
 */
@Slf4j
@Service("cascadingNodeStaffingSubtreeService")
@RequiredArgsConstructor
public class CascadingNodeStaffingSubtreeService implements NodeStaffingSubtreeUseCase {

    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public void syncStaffingToSubtree(NodeStaffingSubtreeContext ctx) {
        switch (ctx.anchorNodeType()) {
            case MODULE -> syncSubtreeFromModule(ctx);
            case WORKSTREAM -> syncSubtreeFromWorkstream(ctx);
            case PROJECT -> syncSubtreeFromProject(ctx);
            case INITIATIVE -> syncSubtreeFromInitiative(ctx);
            case MEASURE, BUSINESS, FOLDER -> {
                // MEASURE: leaf. BUSINESS/FOLDER: staffing 트리 API 범위 밖.
            }
        }
    }

    private void syncSubtreeFromModule(NodeStaffingSubtreeContext ctx) {
        Long moduleId = ctx.anchorNodeId();
        int workstreams = nodeWorkstreamRepository.bulkUpdateSubtreeStaffingUnderModule(
                moduleId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int projects = nodeProjectRepository.bulkUpdateSubtreeStaffingUnderModule(
                moduleId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int initiatives = nodeInitiativeRepository.bulkUpdateSubtreeStaffingUnderModule(
                moduleId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int measures = nodeMeasureRepository.bulkUpdateSubtreeStaffingUnderModule(
                moduleId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        log.info(
                "Subtree staffing sync from MODULE anchorNodeId={} businessId={}: workstreamRows={}, projectRows={}, "
                        + "initiativeRows={}, measureRows={}",
                moduleId, ctx.businessId(), workstreams, projects, initiatives, measures);
    }

    private void syncSubtreeFromWorkstream(NodeStaffingSubtreeContext ctx) {
        Long workstreamId = ctx.anchorNodeId();
        int projects = nodeProjectRepository.bulkUpdateSubtreeStaffingUnderWorkstream(
                workstreamId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int initiatives = nodeInitiativeRepository.bulkUpdateSubtreeStaffingUnderWorkstream(
                workstreamId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int measures = nodeMeasureRepository.bulkUpdateSubtreeStaffingUnderWorkstream(
                workstreamId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        log.info(
                "Subtree staffing sync from WORKSTREAM anchorNodeId={} businessId={}: projectRows={}, "
                        + "initiativeRows={}, measureRows={}",
                workstreamId, ctx.businessId(), projects, initiatives, measures);
    }

    private void syncSubtreeFromProject(NodeStaffingSubtreeContext ctx) {
        Long projectId = ctx.anchorNodeId();
        int initiatives = nodeInitiativeRepository.bulkUpdateSubtreeStaffingUnderProject(
                projectId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        int measures = nodeMeasureRepository.bulkUpdateSubtreeStaffingUnderProject(
                projectId, ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        log.info(
                "Subtree staffing sync from PROJECT anchorNodeId={} businessId={}: initiativeRows={}, measureRows={}",
                projectId, ctx.businessId(), initiatives, measures);
    }

    private void syncSubtreeFromInitiative(NodeStaffingSubtreeContext ctx) {
        int measures = nodeMeasureRepository.bulkUpdateSubtreeStaffingUnderInitiative(
                ctx.anchorNodeId(), ctx.businessId(),
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
        log.info(
                "Subtree staffing sync from INITIATIVE anchorNodeId={} businessId={}: measureRows={}",
                ctx.anchorNodeId(), ctx.businessId(), measures);
    }
}
