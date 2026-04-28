package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeProjectRepository;
import com.lge.winx.biz.biznodes.persistence.repository.NodeWorkstreamRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 상위 노드의 staffing을 하위 subtree에 동기화하는 구현체이다.
 *
 * 이 구현체는 상속 경로를 따라 내려가며 하위 노드의 staffing 4명 PMO/Leader/Controller/Coach 4개 필드를 부모 기준으로 다시 맞추는 정책이다.
 *
 * 전파 규칙은 다음과 같다.
 * 직계 하위 중 {@code isAuthInheritanceDetached=false && isActive = true && isTmp = false}인 노드만 다음 단계 전파 대상으로 본다.
 * {@code detached=true}인 노드는 자기 자신도 전파 대상이 아니고, 그 하위 subtree도 더 내려가지 않는다.
 * 전파 대상이 된 하위 노드 중 staffing 4개 필드 중 하나라도 다른 노드만 부모 기준 값으로 동기화한다.
 *
 */
@Slf4j
@Service("inheritedNodeStaffingSubtreeUseCase")
@RequiredArgsConstructor
public class InheritedNodeStaffingSubtreeSyncService implements NodeStaffingSubtreeUseCase {

    private final NodeWorkstreamRepository nodeWorkstreamRepository;
    private final NodeProjectRepository nodeProjectRepository;
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final NodeMeasureRepository nodeMeasureRepository;

    @Override
    public void syncStaffingToSubtree(NodeStaffingSubtreeContext context) {
        // 이 구현체를 호출하는 쪽에서는 subtree 하위 노드를 부모 staffing 4명 전체와
        // 동일하게 맞추려는 의도로 들어온다고 본다.
        // 따라서 context의 update 플래그는 사실상 모두 true라는 전제로 동작하고,
        // 여기서는 anchor 타입을 기준으로 실제 트리 구조에 맞는 하위 전파만 수행한다.
        switch (context.anchorNodeType()) {
            case MODULE -> syncSubtreeFromModule(context);
            case WORKSTREAM -> syncSubtreeFromWorkstream(context);
            case PROJECT -> syncSubtreeFromProject(context);
            case INITIATIVE -> syncSubtreeFromInitiative(context);
            case MEASURE, BUSINESS, FOLDER -> {
                // MEASURE는 leaf라 하위 전파가 없고,
                // BUSINESS/FOLDER는 staffing subtree sync 범위 밖이다.
            }
        }
    }

    private void syncSubtreeFromModule(NodeStaffingSubtreeContext ctx) {
        Long moduleId = ctx.anchorNodeId();

        // 1) module 바로 아래에서 상속 중인 workstream을 찾는다.
        Set<Long> workstreamIds = toSet(
                nodeWorkstreamRepository.findInheritedWorkstreamIdsByModuleId(moduleId, ctx.businessId()));
        int workstreams = bulkUpdateWorkstreams(workstreamIds, ctx);

        // 2) 방금 통과한 workstream 하위에서 상속 중인 project를 찾는다.
        Set<Long> projectIds = toSet(
                nodeProjectRepository.findInheritedProjectIdsByWorkstreamIds(workstreamIds, ctx.businessId()));
        int projects = bulkUpdateProjects(projectIds, ctx);

        // 3) initiative는 workstream 바로 아래에 있을 수도 있고,
        //    project 아래에 있을 수도 있으므로 두 경로를 합쳐서 처리한다.
        Set<Long> initiativeIds = union(
                nodeInitiativeRepository.findInheritedInitiativeIdsByWorkstreamIds(workstreamIds, ctx.businessId()),
                nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(projectIds, ctx.businessId())
        );
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);

        // 4) measure는 항상 initiative 아래에만 있으므로 마지막에 initiative 기준으로만 찾으면 된다.
        Set<Long> measureIds = toSet(
                nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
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

        // workstream 아래 상속 중인 project를 찾는다.
        Set<Long> projectIds = toSet(
                nodeProjectRepository.findInheritedProjectIdsByWorkstreamIds(workstreamIds, ctx.businessId()));
        int projects = bulkUpdateProjects(projectIds, ctx);

        // initiative는 workstream 직속일 수도 있고 project 하위일 수도 있으므로 두 경로를 모두 합친다.
        Set<Long> initiativeIds = union(
                nodeInitiativeRepository.findInheritedInitiativeIdsByWorkstreamIds(workstreamIds, ctx.businessId()),
                nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(projectIds, ctx.businessId())
        );
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);

        Set<Long> measureIds = toSet(
                nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);

        logSubtreeSync("WORKSTREAM", workstreamId, ctx, new SubtreeSyncResult(
                Set.of(), 0,
                projectIds, projects,
                initiativeIds, initiatives,
                measureIds, measures));
    }

    private void syncSubtreeFromProject(NodeStaffingSubtreeContext ctx) {
        Long projectId = ctx.anchorNodeId();

        // project 아래에서는 initiative -> measure 순서로만 내려간다.
        Set<Long> initiativeIds = toSet(
                nodeInitiativeRepository.findInheritedInitiativeIdsByProjectIds(Set.of(projectId), ctx.businessId()));
        int initiatives = bulkUpdateInitiatives(initiativeIds, ctx);

        Set<Long> measureIds = toSet(
                nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(initiativeIds, ctx.businessId()));
        int measures = bulkUpdateMeasures(measureIds, ctx);

        logSubtreeSync("PROJECT", projectId, ctx, new SubtreeSyncResult(
                Set.of(), 0,
                Set.of(), 0,
                initiativeIds, initiatives,
                measureIds, measures));
    }

    private void syncSubtreeFromInitiative(NodeStaffingSubtreeContext ctx) {
        // initiative 아래에는 measure만 있으므로 마지막 leaf 단계만 처리한다.
        Set<Long> measureIds = toSet(
                nodeMeasureRepository.findInheritedMeasureIdsByInitiativeIds(Set.of(ctx.anchorNodeId()), ctx.businessId()));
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
        // 이 정책에서는 inherited 하위 노드의 staffing 4개를 모두 부모 기준 값으로 한 번에 덮어쓴다.
        return nodeWorkstreamRepository.bulkUpdateWorkstreamsByIds(
                ids,
                true, ctx.pmoId(),
                true, ctx.moduleLeaderId(),
                true, ctx.moduleControllerId(),
                true, ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateProjects(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        // detached 값은 유지하고 staffing 4개와 수정자 정보만 갱신한다.
        return nodeProjectRepository.bulkUpdateProjectsByIds(
                ids,
                true, ctx.pmoId(),
                true, ctx.moduleLeaderId(),
                true, ctx.moduleControllerId(),
                true, ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateInitiatives(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        // inherited initiative만 대상으로 부모 기준 staffing 4개를 모두 동기화한다.
        return nodeInitiativeRepository.bulkUpdateInitiativesByIds(
                ids,
                true, ctx.pmoId(),
                true, ctx.moduleLeaderId(),
                true, ctx.moduleControllerId(),
                true, ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private int bulkUpdateMeasures(Set<Long> ids, NodeStaffingSubtreeContext ctx) {
        if (ids.isEmpty()) {
            return 0;
        }
        // measure는 leaf이므로 하위 단계 없이 여기서 끝난다.
        return nodeMeasureRepository.bulkUpdateMeasuresByIds(
                ids,
                true, ctx.pmoId(),
                true, ctx.moduleLeaderId(),
                true, ctx.moduleControllerId(),
                true, ctx.boardCoachId(),
                ctx.updId(), ctx.updDtm());
    }

    private Set<Long> union(Collection<Long> left, Collection<Long> right) {
        // initiative처럼 여러 부모 경로에서 id가 모일 수 있으므로 중복 제거가 필요하다.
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
        // 로그를 볼 때 순서가 너무 흔들리지 않도록 LinkedHashSet으로 고정한다.
        return new LinkedHashSet<>(ids);
    }

    private void logSubtreeSync(
            String anchorType,
            Long anchorNodeId,
            NodeStaffingSubtreeContext ctx,
            SubtreeSyncResult result
    ) {
        // info에는 단계별 반영 건수를 요약해서 남기고,
        // debug에는 실제 반영 대상 id 집합을 남긴다.
        log.info(
                "===> [InheritedNodeStaffingSubtreeSyncService] Inherited subtree staffing sync from {} anchorNodeId={} businessId={}: "
                        + "workstreamRows={}, projectRows={}, initiativeRows={}, measureRows={}",
                anchorType, anchorNodeId, ctx.businessId(),
                result.workstreams(), result.projects(), result.initiatives(), result.measures());

        log.debug(
                "===> [InheritedNodeStaffingSubtreeSyncService] Inherited subtree staffing sync from {} anchorNodeId={}: workstreamIds={}, projectIds={}, initiativeIds={}, measureIds={}",
                anchorType, anchorNodeId,
                result.workstreamIds(), result.projectIds(), result.initiativeIds(), result.measureIds());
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
