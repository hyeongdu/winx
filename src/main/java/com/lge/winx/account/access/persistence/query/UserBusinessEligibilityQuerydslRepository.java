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

    public boolean existsEligibleStaffingUser(Long userId, Long businessId, int minRoleLevel) {
        Integer fetchOne = queryFactory
                .selectOne()
                .from(userAuthority)
                .join(user).on(user.userCode.eq(userAuthority.userCode).and(user.useFlag.eq("Y")))
                .join(nodeBusiness).on(nodeBusiness.code.eq(userAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(authority.useFlag.eq("Y")))
                .join(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .where(user.ifUserId.eq(userId)
                        .and(nodeBusiness.id.eq(businessId))
                        .and(userAuthority.useFlag.eq("Y"))
                        .and(role.level.goe(minRoleLevel)))
                .fetchFirst();
        return fetchOne != null;
    }
}
