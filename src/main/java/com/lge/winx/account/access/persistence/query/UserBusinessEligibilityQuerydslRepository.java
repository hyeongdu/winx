package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QUserBusiness.userBusiness;
import static com.lge.winx.account.user.persistence.entity.QUser.user;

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
                .from(userBusiness)
                .join(user).on(user.ifUserId.eq(userBusiness.userId).and(user.isActive.isTrue()))
                .join(role).on(role.code.eq(userBusiness.roleCode).and(role.isActive.isTrue()))
                .where(userBusiness.userId.eq(userId)
                        .and(userBusiness.nodeBusinessId.eq(businessId))
                        .and(userBusiness.isActive.isTrue())
                        .and(role.level.goe(minRoleLevel)))
                .fetchFirst();
        return fetchOne != null;
    }
}
