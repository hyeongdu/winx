package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InitiativeContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<InitiativeContextDto> findContextByInitiativeId(Long initiativeId) {
        InitiativeContextDto dto = queryFactory
                .select(Projections.constructor(
                        InitiativeContextDto.class,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        nodeModule.id,
                        nodeModule.name,
                        nodeWorkstream.id,
                        nodeWorkstream.name,
                        nodeProject.id,
                        nodeProject.name,
                        nodeInitiative.id,
                        nodeInitiative.name))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(
                        nodeBusiness.id.eq(nodeModule.nodeBusinessId)
                                .or(nodeBusiness.id.eq(nodeFolder.nodeBusinessId)))
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }
}
