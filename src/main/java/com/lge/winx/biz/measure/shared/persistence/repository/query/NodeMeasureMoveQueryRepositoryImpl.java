package com.lge.winx.biz.measure.shared.persistence.repository.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureMoveQueryRepositoryImpl implements NodeMeasureMoveQueryRepository {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<NodeMeasure> findActiveByModuleId(Long moduleId) {
        return withProject(baseQuery())
                .join(nodeWorkstream).on(nodeWorkstream.id.eq(effectiveWorkstreamId()))
                .where(nodeWorkstream.nodeModuleId.eq(moduleId))
                .fetch();
    }

    @Override
    public List<NodeMeasure> findActiveByWorkstreamId(Long workstreamId) {
        return withProject(baseQuery())
                .where(effectiveWorkstreamId().eq(workstreamId))
                .fetch();
    }

    @Override
    public List<NodeMeasure> findActiveByProjectId(Long projectId) {
        return baseQuery()
                .where(nodeInitiative.nodeProjectId.eq(projectId))
                .fetch();
    }

    @Override
    public List<NodeMeasure> findActiveByInitiativeId(Long initiativeId) {
        return baseQuery()
                .where(nodeMeasure.nodeInitiativeId.eq(initiativeId))
                .fetch();
    }

    private JPAQuery<NodeMeasure> baseQuery() {
        return queryFactory
                .select(nodeMeasure)
                .from(nodeMeasure)
                .join(nodeMeasure.nodeInitiative, nodeInitiative)
                .where(activeMeasure())
                .orderBy(nodeMeasure.id.asc());
    }

    private JPAQuery<NodeMeasure> withProject(JPAQuery<NodeMeasure> query) {
        return query.leftJoin(nodeInitiative.nodeProject, nodeProject);
    }

    private NumberExpression<Long> effectiveWorkstreamId() {
        return nodeProject.nodeWorkstreamId.coalesce(nodeInitiative.nodeWorkstreamId);
    }

    private BooleanExpression activeMeasure() {
        return nodeMeasure.isActive.isTrue();
    }
}
