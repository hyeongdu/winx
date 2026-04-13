package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeDeleteHistory.nodeDeleteHistory;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeDeleteHistoryDetail.nodeDeleteHistoryDetail;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodePermanentDeleteQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public boolean existsUnrestoredModuleHistoryByFolderIds(List<Long> folderIds, List<Long> excludedModuleIds) {
        if (folderIds == null || folderIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeModule).on(nodeModule.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.MODULE)
                        .and(nodeModule.nodeFolderId.in(folderIds))
                        .and(nodeModule.isActive.isFalse())
                        .and(notIn(nodeModule.id, excludedModuleIds)))
                .fetchFirst() != null;
    }

    public boolean existsUnrestoredWorkstreamHistoryByModuleIds(List<Long> moduleIds, List<Long> excludedWorkstreamIds) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeWorkstream).on(nodeWorkstream.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.WORKSTREAM)
                        .and(nodeWorkstream.nodeModuleId.in(moduleIds))
                        .and(nodeWorkstream.isActive.isFalse())
                        .and(notIn(nodeWorkstream.id, excludedWorkstreamIds)))
                .fetchFirst() != null;
    }

    public boolean existsUnrestoredProjectHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedProjectIds) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeProject).on(nodeProject.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.PROJECT)
                        .and(nodeProject.nodeWorkstreamId.in(workstreamIds))
                        .and(nodeProject.isActive.isFalse())
                        .and(notIn(nodeProject.id, excludedProjectIds)))
                .fetchFirst() != null;
    }

    public boolean existsUnrestoredInitiativeHistoryByProjectIds(List<Long> projectIds, List<Long> excludedInitiativeIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.INITIATIVE)
                        .and(nodeInitiative.nodeProjectId.in(projectIds))
                        .and(nodeInitiative.isActive.isFalse())
                        .and(notIn(nodeInitiative.id, excludedInitiativeIds)))
                .fetchFirst() != null;
    }

    public boolean existsUnrestoredInitiativeHistoryByWorkstreamIds(List<Long> workstreamIds, List<Long> excludedInitiativeIds) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeInitiative).on(nodeInitiative.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.INITIATIVE)
                        .and(nodeInitiative.nodeWorkstreamId.in(workstreamIds))
                        .and(nodeInitiative.isActive.isFalse())
                        .and(notIn(nodeInitiative.id, excludedInitiativeIds)))
                .fetchFirst() != null;
    }

    public boolean existsUnrestoredMeasureHistoryByInitiativeIds(List<Long> initiativeIds, List<Long> excludedMeasureIds) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return false;
        }
        return queryFactory.selectOne()
                .from(nodeDeleteHistoryDetail)
                .join(nodeDeleteHistory).on(nodeDeleteHistory.id.eq(nodeDeleteHistoryDetail.nodeDeleteHistoryId))
                .join(nodeMeasure).on(nodeMeasure.id.eq(nodeDeleteHistoryDetail.nodeRefId))
                .where(baseCondition(NodeDeleteTableCode.MEASURE)
                        .and(nodeMeasure.nodeInitiativeId.in(initiativeIds))
                        .and(nodeMeasure.isActive.isFalse())
                        .and(notIn(nodeMeasure.id, excludedMeasureIds)))
                .fetchFirst() != null;
    }

    private BooleanExpression baseCondition(NodeDeleteTableCode tableCode) {
        return nodeDeleteHistory.isRollback.isFalse()
                .and(nodeDeleteHistoryDetail.nodeDeleteTableCode.eq(tableCode.code()));
    }

    private BooleanExpression notIn(NumberPath<Long> path, List<Long> excludedIds) {
        if (excludedIds == null || excludedIds.isEmpty()) {
            return null;
        }
        return path.notIn(excludedIds);
    }
}
