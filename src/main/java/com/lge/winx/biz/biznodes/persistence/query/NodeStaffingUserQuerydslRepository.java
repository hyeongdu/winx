package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QUserAuthority.userAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.common.persistence.entity.QDepartment.department;
import static com.lge.winx.common.persistence.entity.QPosition.position;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringExpression;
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

    public List<UserStaffingDto> findCandidatesByBusinessId(Long businessId, String lang) {
        StringExpression deptNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);

        StringExpression posNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(position.nameEn)
                .otherwise(position.name);

        BooleanBuilder where = new BooleanBuilder()
                .and(nodeBusiness.id.eq(businessId))
                .and(user.useFlag.eq("Y"))
                .and(userAuthority.useFlag.eq("Y"))
                .and(authority.useFlag.eq("Y"));

        return queryFactory
                .select(Projections.constructor(
                        UserStaffingDto.class,
                        user.ifUserId,
                        user.userName,
                        user.mailAddr,
                        user.departmentCode,
                        deptNameExpr,
                        user.positionCode,
                        posNameExpr,
                        role.code,
                        role.name))
                .from(nodeBusiness)
                .join(userAuthority).on(userAuthority.responsibilityOptionCode.eq(nodeBusiness.code))
                .join(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(authority.useFlag.eq("Y")))
                .join(user).on(user.userCode.eq(userAuthority.userCode)
                        .and(user.useFlag.eq("Y")))
                .leftJoin(department).on(department.code.eq(user.departmentCode)
                        .and(department.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode)
                        .and(position.isActive.isTrue()))
                .leftJoin(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .distinct()
                .where(where)
                .fetch();
    }

    public List<UserStaffingDto> findUsersByBusinessIdAndUserIds(Long businessId, List<Long> userIds, String lang) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        StringExpression deptNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);

        StringExpression posNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(position.nameEn)
                .otherwise(position.name);
        BooleanExpression userActive = Expressions.booleanTemplate(
                "case when {0} = 'Y' then true else false end",
                user.useFlag);
        BooleanExpression userBusinessActive = Expressions.booleanTemplate(
                "case when {0} = 'Y' and {1} = 'Y' then true else false end",
                userAuthority.useFlag,
                authority.useFlag);

        return queryFactory
                .select(Projections.constructor(
                        UserStaffingDto.class,
                        user.ifUserId,
                        user.userName,
                        user.mailAddr,
                        user.departmentCode,
                        deptNameExpr,
                        user.positionCode,
                        posNameExpr,
                        role.code,
                        role.name,
                        userActive,
                        userBusinessActive))
                .from(nodeBusiness)
                .join(user).on(user.ifUserId.in(userIds))
                .leftJoin(userAuthority).on(userAuthority.userCode.eq(user.userCode)
                        .and(userAuthority.responsibilityOptionCode.eq(nodeBusiness.code)))
                .leftJoin(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(nodeBusiness.code)))
                .leftJoin(department).on(department.code.eq(user.departmentCode)
                        .and(department.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode)
                        .and(position.isActive.isTrue()))
                .leftJoin(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .distinct()
                .where(nodeBusiness.id.eq(businessId)
                        .and(user.ifUserId.in(userIds)))
                .fetch();
    }
}
