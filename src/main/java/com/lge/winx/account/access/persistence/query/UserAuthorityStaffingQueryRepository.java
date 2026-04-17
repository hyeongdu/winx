package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QSystemUserAuthority.systemUserAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.common.persistence.entity.QDepartment.department;
import static com.lge.winx.common.persistence.entity.QLegalEntity.legalEntity;
import static com.lge.winx.common.persistence.entity.QPosition.position;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.StringExpression;
import com.querydsl.jpa.impl.JPAQuery;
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
public class UserAuthorityStaffingQueryRepository {

    private static final String SYSTEM_ADMIN_OPTION_CODE = "S0000";

    private final JPAQueryFactory queryFactory;

    /**
     * 공통 base query
     *
     * - nodeBusiness 는 admin(S0000) row 도 살아야 해서 left join
     * - authority 는 userAuthority.responsibilityOptionCode 기준으로 join
     */
    private JPAQuery<?> baseQuery() {
        return queryFactory
                .from(systemUserAuthority)
                .join(user).on(user.userCode.eq(systemUserAuthority.userCode)
                        .and(user.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.code.eq(systemUserAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(authority).on(authority.responsibilityCode.eq(systemUserAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(systemUserAuthority.responsibilityOptionCode))
                        .and(authority.useFlag.eq("Y")))
                .join(role).on(role.code.eq(authority.roleCode)
                        .and(role.isActive.isTrue()))
                .where(systemUserAuthority.useFlag.eq("Y"));
    }

    /**
     * 역할 정책
     * - BOARD_COACH: exact match
     * - 나머지: minimum level 이상
     */
    private BooleanExpression eligibleRoleCondition(CandidateType candidateType) {
        if (candidateType.isExactMatch()) {
            return role.code.eq(candidateType.getRoleCode());
        }
        return role.level.goe(candidateType.getMinimumRoleLevel());
    }

    /**
     * 범위 정책
     * - BOARD_COACH: 해당 사업 소속만
     * - 나머지: 해당 사업 소속 또는 시스템 admin
     */
    private BooleanExpression businessScopeCondition(Long businessId, CandidateType candidateType) {
        BooleanExpression businessMember = nodeBusiness.id.eq(businessId);

        if (CandidateType.BOARD_COACH.equals(candidateType)) {
            return businessMember;
        }

        return businessMember.or(systemUserAuthority.responsibilityOptionCode.eq(SYSTEM_ADMIN_OPTION_CODE));
    }

    public List<UserStaffingCandidateDto> findEligibleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    ) {
        StringExpression departmentNameExpr = getDepartmentNameExpr(lang);
        StringExpression legalEntityNameExpr = getLegalEntityNameExpr(lang);
        StringExpression positionNameExpr = getPositionNameExpr(lang);

        List<UserStaffingCandidateDto> rows = baseQuery()
                .leftJoin(department).on(department.code.eq(user.departmentCode)
                        .and(department.isActive.isTrue()))
                .leftJoin(legalEntity).on(legalEntity.code.eq(user.legalEntityCode)
                        .and(legalEntity.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode)
                        .and(position.isActive.isTrue()))
                .where(
                        businessScopeCondition(businessId, candidateType),
                        eligibleRoleCondition(candidateType)
                )
                .select(Projections.constructor(
                        UserStaffingCandidateDto.class,
                        user.id,
                        user.name,
                        user.email,
                        user.departmentCode,
                        departmentNameExpr,
                        user.legalEntityCode,
                        legalEntityNameExpr,
                        user.positionCode,
                        positionNameExpr,
                        role.code,
                        role.name
                ))
                .distinct()
                .fetch();

        return dedupeCandidates(businessId, rows);
    }

    public boolean existsEligibleUser(
            Long userId,
            Long businessId,
            CandidateType candidateType
    ) {
        Integer fetchOne = baseQuery()
                .where(
                        user.id.eq(userId),
                        businessScopeCondition(businessId, candidateType),
                        eligibleRoleCondition(candidateType)
                )
                .select(Expressions.ONE)
                .fetchFirst();

        return fetchOne != null;
    }

    public List<UserStaffingCandidateDto> findExactRoleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    ) {
        if (!candidateType.isExactMatch()) {
            throw new IllegalArgumentException("findExactRoleCandidates only supports exact-match candidate types.");
        }

        StringExpression departmentNameExpr = getDepartmentNameExpr(lang);
        StringExpression legalEntityNameExpr = getLegalEntityNameExpr(lang);
        StringExpression positionNameExpr = getPositionNameExpr(lang);

        List<UserStaffingCandidateDto> rows = baseQuery()
                .leftJoin(department).on(department.code.eq(user.departmentCode)
                        .and(department.isActive.isTrue()))
                .leftJoin(legalEntity).on(legalEntity.code.eq(user.legalEntityCode)
                        .and(legalEntity.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode)
                        .and(position.isActive.isTrue()))
                .where(
                        businessScopeCondition(businessId, candidateType),
                        role.code.eq(candidateType.getRoleCode())
                )
                .select(Projections.constructor(
                        UserStaffingCandidateDto.class,
                        user.id,
                        user.name,
                        user.email,
                        user.departmentCode,
                        departmentNameExpr,
                        user.legalEntityCode,
                        legalEntityNameExpr,
                        user.positionCode,
                        positionNameExpr,
                        role.code,
                        role.name
                ))
                .distinct()
                .fetch();

        return dedupeCandidates(businessId, rows);
    }

    private StringExpression getDepartmentNameExpr(String lang) {
        return new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(department.nameEn)
                .otherwise(department.name);
    }

    private StringExpression getPositionNameExpr(String lang) {
        return new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(position.nameEn)
                .otherwise(position.name);
    }

    private StringExpression getLegalEntityNameExpr(String lang) {
        return new CaseBuilder()
                .when(Expressions.asString("en").equalsIgnoreCase(lang))
                .then(legalEntity.nameEn)
                .otherwise(legalEntity.name);
    }

    /**
     * 같은 user가 여러 row로 조회될 수 있으므로 dedupe
     *
     * 현재 정책:
     * - 같은 userId에 대해 같은 roleCode면 허용
     * - 다른 roleCode면 데이터 이상으로 간주
     */
    private List<UserStaffingCandidateDto> dedupeCandidates(Long businessId, List<UserStaffingCandidateDto> rows) {
        Map<Long, UserStaffingCandidateDto> byUserId = new LinkedHashMap<>();

        for (UserStaffingCandidateDto row : rows) {
            Long userId = row.getUserId();
            if (userId == null) {
                continue;
            }

            UserStaffingCandidateDto existing = byUserId.get(userId);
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

            log.error("===> [UserAuthorityStaffingQueryRepository] active role conflict. userId={}, businessId={}, existingRoleCode={}, currentRoleCode={}",
                    userId, businessId, existingRoleCode, currentRoleCode);

            throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
        }

        return List.copyOf(byUserId.values());
    }
}
