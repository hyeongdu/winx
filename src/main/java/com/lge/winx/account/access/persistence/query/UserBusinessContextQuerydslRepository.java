package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QUserBusiness.userBusiness;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<UserBusinessContextDto> findContext(Long userId, Long businessId) {
        UserBusinessContextDto dto = queryFactory
                .select(Projections.constructor(
                        UserBusinessContextDto.class,
                        user.ifUserId,
                        user.userName,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        role.code,
                        role.name))
                .from(userBusiness)
                .join(user).on(user.ifUserId.eq(userBusiness.userId).and(user.isActive.isTrue()))
                .join(nodeBusiness).on(nodeBusiness.id.eq(userBusiness.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .leftJoin(role).on(role.code.eq(userBusiness.roleCode).and(role.isActive.isTrue()))
                .where(userBusiness.userId.eq(userId)
                        .and(userBusiness.nodeBusinessId.eq(businessId))
                        .and(userBusiness.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }
}
