package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QUserAuthority.userAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.common.persistence.entity.QDepartment.department;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class UserBusinessCandidateQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public List<UserBusinessContextDto> findCandidatesByMinimumRoleLevel(Long businessId, int minimumRoleLevel, String lang) {
        StringExpression departmentNameExpr = new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);
        BooleanBuilder where = new BooleanBuilder()
                .and(nodeBusiness.id.eq(businessId))
                .and(userAuthority.useFlag.eq("Y"))
                .and(authority.roleCode.isNotNull())
                .and(role.level.goe(minimumRoleLevel));

        List<UserBusinessContextDto> rows = queryFactory
                .select(Projections.constructor(
                        UserBusinessContextDto.class,
                        user.ifUserId,
                        user.userName,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        role.code,
                        role.name,
                        user.departmentCode,
                        departmentNameExpr))
                .from(userAuthority)
                .join(user).on(user.userCode.eq(userAuthority.userCode).and(user.useFlag.eq("Y")))
                .leftJoin(department).on(department.code.eq(user.departmentCode))
                .join(nodeBusiness).on(nodeBusiness.code.eq(userAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(authority.useFlag.eq("Y")))
                .join(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .where(where)
                .distinct()
                .fetch();
        return dedupeCandidates(businessId, rows);
    }

    private List<UserBusinessContextDto> dedupeCandidates(Long businessId, List<UserBusinessContextDto> rows) {
        Map<Long, UserBusinessContextDto> byUserId = new LinkedHashMap<>();
        for (UserBusinessContextDto row : rows) {
            Long userId = row.getUserId();
            if (userId == null) {
                continue;
            }
            UserBusinessContextDto existing = byUserId.get(userId);
            if (existing == null) {
                byUserId.put(userId, row);
                continue;
            }
            String existingRoleCode = existing.getRoleCode();
            String currentRoleCode = row.getRoleCode();
            if ((existingRoleCode == null && currentRoleCode == null)
                    || (existingRoleCode != null && existingRoleCode.equals(currentRoleCode))) {
                continue;
            }
            log.error("===> [UserBusinessCandidateQuerydslRepository] active role data conflict. userId={}, businessId={}",
                    userId, businessId);
            throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
        }
        return List.copyOf(byUserId.values());
    }
}
