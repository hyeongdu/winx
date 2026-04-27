package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 상위 노드 staffing을 서브트리(하위 계층)에 맞춘다. 계층(엔티티 타입)마다 벌크 UPDATE 1회씩 수행한다.
 * 변경된 필드만 전파하며, 변경되지 않은 필드는 하위 노드의 기존 값을 유지한다.
 * 정책 변경 시 {@link NodeStaffingSubtreeUseCase}의 다른 구현으로 교체하면 된다.
 */
@Slf4j
@Service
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
        Set<Long> workstreamIds = toSet(nodeWorkstreamRepository.findInheritedWorkstreamIdsByModuleId(moduleId, ctx.businessId()));
        int workstreams = bulkUpdateWorkstreams(workstreamIds, ctx);

        Set<Long> projectIds = toSet(nodeProjectRepository.findInheritedProjectIdsByWorkstreamIds(workstreamIds, ctx.businessId()));
        int projects = bulkUpdateProjects(projectIds, ctx);

        Set<Long> initiativeIds = union(
                nodeInitiativeRepository.findInheritedInitiativeIdsByWorkstreamIds(workstreamIds, ctx.businessId()),
                nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(projectIds, ctx.businessId())
        );
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);

        Set<Long> measureIds = toSet(nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);
        logSubtreeSync("MODULE", moduleId, ctx, new SubtreeSyncResult(
                workstreamIds, workstreams,
                projectIds, projects,
                initiativeIds, initiatives,
                measureIds, measures));
    }

    private void syncSubtreeFromWorkstream(NodeStaffingSubtreeContext ctx) {
        Long workstreamId = ctx.anchorNodeId();
        Set<Long> workstreamIds = Set.of(workstreamId);
        Set<Long> projectIds = toSet(nodeProjectRepository.findInheritedProjectIdsByWorkstreamIds(workstreamIds, ctx.businessId()));
        int projects = bulkUpdateProjects(projectIds, ctx);

        Set<Long> initiativeIds = union(
                nodeInitiativeRepository.findInheritedInitiativeIdsByWorkstreamIds(workstreamIds, ctx.businessId()),
                nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(projectIds, ctx.businessId())
        );
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);

        Set<Long> measureIds = toSet(nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);
        logSubtreeSync("WORKSTREAM", workstreamId, ctx, new SubtreeSyncResult(
                Set.of(), 0,
                projectIds, projects,
                initiativeIds, initiatives,
                measureIds, measures));
    }

    private void syncSubtreeFromProject(NodeStaffingSubtreeContext ctx) {
        Long projectId = ctx.anchorNodeId();
        Set<Long> initiativeIds = toSet(nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(
                Set.of(projectId), ctx.businessId()));
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);
        Set<Long> measureIds = toSet(nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);
        logSubtreeSync("PROJECT", projectId, ctx, new SubtreeSyncResult(
                Set.of(), 0,
                Set.of(), 0,
                initiativeIds, initiatives,
                measureIds, measures));
    }

    private void syncSubtreeFromInitiative(NodeStaffingSubtreeContext ctx) {
        Set<Long> measureIds = toSet(nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(
                Set.of(ctx.anchorNodeId()), ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);
        logSubtreeSync("INITIATIVE", ctx.anchorNodeId(), ctx, new SubtreeSyncResult(
                Set.of(), 0,
                Set.of(), 0,
                Set.of(), 0,
                measureIds, measures));
    }

    private int bulkUpdateWorkstreams(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        return nodeWorkstreamRepository.bulkUpdateWorkstreamsByIds(
                ids,
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateProjects(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        return nodeProjectRepository.bulkUpdateProjectsByIds(
                ids,
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateInitiatives(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        return nodeInitiativeRepository.bulkUpdateInitiativesByIds(
                ids,
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateMeasures(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        return nodeMeasureRepository.bulkUpdateMeasuresByIds(
                ids,
                ctx.updatePmo(), ctx.pmoId(),
                ctx.updateLeader(), ctx.moduleLeaderId(),
                ctx.updateController(), ctx.moduleControllerId(),
                ctx.updateCoach(), ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private Set<Long> union(Collection<Long> left, Collection<Long> right) {
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        if (left != null) {
            ids.addAll(left);
        }
        if (right != null) {
            ids.addAll(right);
        }
        return ids;
    }

    private Set<Long> toSet(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        return new LinkedHashSet<>(ids);
    }

    private void logSubtreeSync(
            String anchorType,
            Long anchorNodeId,
            NodeStaffingSubtreeContext ctx,
            SubtreeSyncResult result
    ) {
        log.info(
                "Subtree staffing sync from {} anchorNodeId={} businessId={} updatedFields={}: "
                        + "workstreamRows={}, projectRows={}, initiativeRows={}, measureRows={}",
                anchorType, anchorNodeId, ctx.businessId(), resolveUpdatedFields(ctx),
                result.workstreams(), result.projects(), result.initiatives(), result.measures());

        log.debug(
                "Subtree staffing sync from {} anchorNodeId={}: workstreamIds={}, projectIds={}, initiativeIds={}, measureIds={}",
                anchorType, anchorNodeId,
                result.workstreamIds(), result.projectIds(), result.initiativeIds(), result.measureIds());
    }

    private List<String> resolveUpdatedFields(NodeStaffingSubtreeContext ctx) {
        List<String> fields = new ArrayList<>();
        if (ctx.updatePmo()) {
            fields.add("PMO");
        }
        if (ctx.updateLeader()) {
            fields.add("MODULE_LEADER");
        }
        if (ctx.updateController()) {
            fields.add("MODULE_CONTROLLER");
        }
        if (ctx.updateCoach()) {
            fields.add("BOARD_COACH");
        }
        return fields;
    }

    private record SubtreeSyncResult(
            Set<Long> workstreamIds,
            int workstreams,
            Set<Long> projectIds,
            int projects,
            Set<Long> initiativeIds,
            int initiatives,
            Set<Long> measureIds,
            int measures
    ) {
    }
}
