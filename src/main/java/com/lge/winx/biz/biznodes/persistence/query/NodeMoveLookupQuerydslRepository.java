package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;

import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMoveLookupQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<Long> findModuleIdByWorkstreamId(Long workstreamId) {
        Long moduleId = queryFactory
                .select(nodeWorkstream.nodeModuleId)
                .from(nodeWorkstream)
                .where(nodeWorkstream.id.eq(workstreamId))
                .fetchOne();
        return Optional.ofNullable(moduleId);
    }

    public Optional<Long> findModuleIdByInitiativeId(Long initiativeId) {
        NumberExpression<Long> effectiveWorkstreamId =
                nodeProject.nodeWorkstreamId.coalesce(nodeInitiative.nodeWorkstreamId);
        Long moduleId = queryFactory
                .select(nodeWorkstream.nodeModuleId)
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(nodeWorkstream.id.eq(effectiveWorkstreamId))
                .where(nodeInitiative.id.eq(initiativeId))
                .fetchOne();
        return Optional.ofNullable(moduleId);
    }
}
