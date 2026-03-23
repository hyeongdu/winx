package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QUserBusiness.userBusiness;
import static com.lge.winx.account.user.persistence.entity.QUser.user;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeStaffingUserQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public List<UserStaffingDto> findCandidatesByBusinessId(Long businessId) {
        BooleanBuilder where = new BooleanBuilder()
                .and(userBusiness.nodeBusinessId.eq(businessId))
                .and(userBusiness.isActive.isTrue())
                .and(userBusiness.roleCode.isNotNull());

        return queryFactory
                .select(Projections.constructor(
                        UserStaffingDto.class,
                        user.ifUserId,
                        user.userName,
                        user.email,
                        user.departmentCode,
                        user.positionCode,
                        role.code,
                        role.name))
                .from(userBusiness)
                .join(user).on(user.ifUserId.eq(userBusiness.userId).and(user.isActive.isTrue()))
                .leftJoin(role).on(role.code.eq(userBusiness.roleCode).and(role.isActive.isTrue()))
                .where(where)
                .fetch();
    }

    public List<UserStaffingDto> findUsersByBusinessIdAndUserIds(Long businessId, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        return queryFactory
                .select(Projections.constructor(
                        UserStaffingDto.class,
                        userBusiness.userId,
                        user.userName,
                        user.email,
                        user.departmentCode,
                        user.positionCode,
                        role.code,
                        role.name,
                        user.isActive,
                        userBusiness.isActive))
                .from(userBusiness)
                .leftJoin(user).on(user.ifUserId.eq(userBusiness.userId))
                .leftJoin(role).on(role.code.eq(userBusiness.roleCode))
                .where(userBusiness.nodeBusinessId.eq(businessId)
                        .and(userBusiness.userId.in(userIds)))
                .fetch();
    }
}
