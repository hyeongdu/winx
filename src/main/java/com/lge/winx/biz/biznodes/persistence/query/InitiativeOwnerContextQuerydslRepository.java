package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;

import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InitiativeOwnerContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<InitiativeOwnerContextDto> findOwnerContextByInitiativeId(Long initiativeId) {
        InitiativeOwnerContextDto dto = queryFactory
                .select(Projections.constructor(
                        InitiativeOwnerContextDto.class,
                        nodeInitiative.pmoId,
                        nodeInitiative.moduleControllerId,
                        nodeInitiative.boardCoachId,
                        nodeInitiative.moduleLeaderId))
                .from(nodeInitiative)
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }
}