package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QUserBusiness.userBusiness;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessCandidateQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public List<UserBusinessContextDto> findCandidates(Long businessId, List<Long> excludedUserIds) {
        BooleanBuilder where = new BooleanBuilder()
                .and(userBusiness.nodeBusinessId.eq(businessId))
                .and(userBusiness.isActive.isTrue())
                .and(userBusiness.roleCode.isNotNull())
                .and(userBusiness.roleCode.ne("01"));

        if (excludedUserIds != null && !excludedUserIds.isEmpty()) {
            where.and(userBusiness.userId.notIn(excludedUserIds));
        }

        return queryFactory
                .select(Projections.constructor(
                        UserBusinessContextDto.class,
                        user.id,
                        user.name,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        role.code,
                        role.name))
                .from(userBusiness)
                .join(user).on(user.id.eq(userBusiness.userId).and(user.isActive.isTrue()))
                .join(nodeBusiness).on(nodeBusiness.id.eq(userBusiness.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(role).on(role.code.eq(userBusiness.roleCode).and(role.isActive.isTrue()))
                .where(where)
                .fetch();
    }
}
