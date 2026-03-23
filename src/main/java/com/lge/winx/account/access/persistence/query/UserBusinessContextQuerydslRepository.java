package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QUserAuthority.userAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class UserBusinessContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<UserBusinessContextDto> findContext(Long userId, Long businessId) {
        List<UserBusinessContextDto> rows = queryFactory
                .select(Projections.constructor(
                        UserBusinessContextDto.class,
                        user.ifUserId,
                        user.userName,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        role.code,
                        role.name))
                .from(userAuthority)
                .join(user).on(user.userCode.eq(userAuthority.userCode).and(user.useFlag.eq("Y")))
                .join(nodeBusiness).on(nodeBusiness.code.eq(userAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .join(authority).on(authority.responsibilityCode.eq(userAuthority.responsibilityCode)
                        .and(authority.responsibilityOptionCode.eq(nodeBusiness.code))
                        .and(authority.useFlag.eq("Y")))
                .leftJoin(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .where(user.ifUserId.eq(userId)
                        .and(nodeBusiness.id.eq(businessId))
                        .and(userAuthority.useFlag.eq("Y")))
                .distinct()
                .fetch();
        return resolveSingleContext(userId, businessId, rows);
    }

    private Optional<UserBusinessContextDto> resolveSingleContext(Long userId, Long businessId, List<UserBusinessContextDto> rows) {
        if (rows == null || rows.isEmpty()) {
            return Optional.empty();
        }

        UserBusinessContextDto resolved = null;
        for (UserBusinessContextDto row : rows) {
            if (resolved == null) {
                resolved = row;
                continue;
            }
            String resolvedRoleCode = resolved.getRoleCode();
            String currentRoleCode = row.getRoleCode();
            if ((resolvedRoleCode == null && currentRoleCode == null)
                    || (resolvedRoleCode != null && resolvedRoleCode.equals(currentRoleCode))) {
                continue;
            }
            log.error("===> [UserBusinessContextQuerydslRepository] active role data conflict. userId={}, businessId={}",
                    userId, businessId);
            throw new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID);
        }

        return Optional.ofNullable(resolved);
    }
}
