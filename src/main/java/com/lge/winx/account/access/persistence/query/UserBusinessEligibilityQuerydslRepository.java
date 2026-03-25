package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QUserAuthority.userAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;

import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessEligibilityQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    /*
     * staffing 가능 여부 판단 기준
     * - user.id -> user.user_code
     * - USER_AUTHORITY.user_code + responsibility_option_code(사업코드)
     * - USER_AUTHORITY.use_flag = 'Y'
     * - USER_AUTHORITY.responsibility_code -> AUTHORITY.responsibility_code
     * - AUTHORITY.use_flag = 'Y'
     * - AUTHORITY.role_code -> role.code
     * - role.level >= minRoleLevel
     *
     * 조회 결과가 없으면 아래 순서로 데이터 확인
     * 1. user.id / user_code / is_active
     * 2. node_business.id / code / is_active
     * 3. USER_AUTHORITY.user_code / responsibility_option_code / responsibility_code / use_flag
     * 4. AUTHORITY.responsibility_code / role_code / use_flag
     * 5. role.code / level / is_active
     */
    public boolean existsEligibleStaffingUser(Long userId, Long businessId, int minRoleLevel) {
        Integer fetchOne = queryFactory
                .selectOne()
                .from(userAuthority)
                .join(user).on(user.userCode.eq(userAuthority.userCode).and(user.isActive.isTrue()))
                .join(nodeBusiness).on(nodeBusiness.code.eq(userAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.useFlag.eq("Y")))
                .join(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .where(user.id.eq(userId)
                        .and(nodeBusiness.id.eq(businessId))
                        .and(userAuthority.useFlag.eq("Y"))
                        .and(role.level.goe(minRoleLevel)))
                .fetchFirst();
        return fetchOne != null;
    }
}
