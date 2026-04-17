package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.common.persistence.entity.QDepartment.department;
import static com.lge.winx.common.persistence.entity.QLegalEntity.legalEntity;
import static com.lge.winx.common.persistence.entity.QPosition.position;

import com.lge.winx.account.access.persistence.entity.QAuthority;
import com.lge.winx.account.access.persistence.entity.QRole;
import com.lge.winx.account.access.persistence.entity.QSystemUserAuthority;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeStaffingUserQuerydslRepository {

    private static final String SYSTEM_ADMIN_OPTION_CODE = "S0000";

    private final JPAQueryFactory queryFactory;

    public List<UserStaffingDto> findUsersByBusinessIdAndUserIds(Long businessId, List<Long> userIds, String lang) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        QSystemUserAuthority businessUserAuthority = new QSystemUserAuthority("businessUserAuthority");
        QAuthority businessAuthority = new QAuthority("businessAuthority");
        QRole businessRole = new QRole("businessRole");
        QSystemUserAuthority systemAdminUserAuthority = new QSystemUserAuthority("systemAdminUserAuthority");
        QAuthority systemAdminAuthority = new QAuthority("systemAdminAuthority");
        QRole systemAdminRole = new QRole("systemAdminRole");

        StringExpression deptNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);

        StringExpression posNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(position.nameEn)
                .otherwise(position.name);
        StringExpression legalEntityNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(legalEntity.nameEn)
                .otherwise(legalEntity.name);
        StringExpression resolvedRoleCode = new CaseBuilder()
                .when(businessRole.code.isNotNull())
                .then(businessRole.code)
                .otherwise(systemAdminRole.code);
        StringExpression resolvedRoleName = new CaseBuilder()
                .when(businessRole.name.isNotNull())
                .then(businessRole.name)
                .otherwise(systemAdminRole.name);
        BooleanExpression userBusinessActive = Expressions.booleanTemplate(
                "case when {0} is not null then true else false end",
                businessAuthority.ifResponsibilityId);
        return queryFactory
                .select(Projections.constructor(
                        UserStaffingDto.class,
                        user.id,
                        user.name,
                        user.email,
                        user.departmentCode,
                        deptNameExpr,
                        user.legalEntityCode,
                        legalEntityNameExpr,
                        user.positionCode,
                        posNameExpr,
                        resolvedRoleCode,
                        resolvedRoleName,
                        user.isActive,
                        userBusinessActive))
                .from(nodeBusiness)
                .join(user).on(user.id.in(userIds))
                .leftJoin(businessUserAuthority).on(businessUserAuthority.userCode.eq(user.userCode)
                        .and(businessUserAuthority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(businessUserAuthority.useFlag.eq("Y")))
                .leftJoin(businessAuthority).on(businessAuthority.responsibilityCode.eq(businessUserAuthority.responsibilityCode)
                        .and(businessAuthority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(businessAuthority.useFlag.eq("Y")))
                .leftJoin(businessRole).on(businessRole.code.eq(businessAuthority.roleCode)
                        .and(businessRole.isActive.isTrue()))
                .leftJoin(systemAdminUserAuthority).on(systemAdminUserAuthority.userCode.eq(user.userCode)
                        .and(systemAdminUserAuthority.responsibilityOptionCode.eq(SYSTEM_ADMIN_OPTION_CODE))
                        .and(systemAdminUserAuthority.useFlag.eq("Y")))
                .leftJoin(systemAdminAuthority).on(systemAdminAuthority.responsibilityCode.eq(systemAdminUserAuthority.responsibilityCode)
                        .and(systemAdminAuthority.responsibilityOptionCode.eq(SYSTEM_ADMIN_OPTION_CODE))
                        .and(systemAdminAuthority.useFlag.eq("Y")))
                .leftJoin(systemAdminRole).on(systemAdminRole.code.eq(systemAdminAuthority.roleCode)
                        .and(systemAdminRole.isActive.isTrue()))
                .leftJoin(department).on(department.code.eq(user.departmentCode)
                        .and(department.isActive.isTrue()))
                .leftJoin(legalEntity).on(legalEntity.code.eq(user.legalEntityCode)
                        .and(legalEntity.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode)
                        .and(position.isActive.isTrue()))
                .distinct()
                .where(nodeBusiness.id.eq(businessId))
                .fetch();
    }
}
