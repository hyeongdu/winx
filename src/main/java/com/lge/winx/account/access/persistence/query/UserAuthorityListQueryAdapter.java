package com.lge.winx.account.access.persistence.query;

import static com.lge.winx.account.access.persistence.entity.QAuthority.authority;
import static com.lge.winx.account.access.persistence.entity.QRole.role;
import static com.lge.winx.account.access.persistence.entity.QSystemUserAuthority.systemUserAuthority;
import static com.lge.winx.account.user.persistence.entity.QUser.user;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.common.persistence.entity.QDepartment.department;
import static com.lge.winx.common.persistence.entity.QLegalEntity.legalEntity;
import static com.lge.winx.common.persistence.entity.QPosition.position;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleQueryRow;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.persistence.port.UserAuthorityListQueryPort;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
@RequiredArgsConstructor
public class UserAuthorityListQueryAdapter implements UserAuthorityListQueryPort {

    private static final List<String> USER_INFORMATION_ROLE_CODES = List.of("01", "02", "03", "04", "05");
    private static final String SYSTEM_ADMIN_OPTION_CODE = "S0000";

    private final JPAQueryFactory queryFactory;

    @Override
    public Page<UserAuthorityListItemDto> findUserAuthorities(UserAuthorityListQuery query, Pageable pageable) {
        List<UserAuthorityListItemDto> content = baseQuery(query)
                .orderBy(toOrderSpecifiers(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = baseCountQuery(query)
                .select(systemUserAuthority.ifUserResponsibilityId.countDistinct())
                .fetchOne();

        return new PageImpl<>(content, pageable, total == null ? 0L : total);
    }

    @Override
    public List<UserAuthorityListItemDto> findUserAuthorities(UserAuthorityListQuery query, Sort sort) {
        return baseQuery(query)
                .orderBy(toOrderSpecifiers(sort))
                .fetch();
    }

    @Override
    public List<BusinessUserSimpleQueryRow> findBusinessUserSimpleRowsByBusinessId(Long businessId) {
        if (businessId == null) {
            return List.of();
        }
        return queryFactory
                .selectDistinct(Projections.constructor(
                        BusinessUserSimpleQueryRow.class,
                        user.id,
                        user.name,
                        user.positionCode))
                .from(systemUserAuthority)
                .join(user).on(user.userCode.eq(systemUserAuthority.userCode).and(user.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.code.eq(systemUserAuthority.responsibilityOptionCode)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeBusiness.id.eq(businessId)
                        .or(systemUserAuthority.responsibilityOptionCode.eq(SYSTEM_ADMIN_OPTION_CODE)))
                .orderBy(user.name.asc(), user.id.asc())
                .fetch();
    }

    private JPAQuery<UserAuthorityListItemDto> baseQuery(UserAuthorityListQuery query) {
        return queryFactory
                .select(Projections.constructor(
                        UserAuthorityListItemDto.class,
                        user.id,
                        user.name,
                        user.email,
                        legalEntity.name,
                        department.name,
                        position.name,
                        nodeBusiness.id,
                        nodeBusiness.name,
                        authority.roleCode,
                        role.name,
                        systemUserAuthority.remarks,
                        systemUserAuthority.creationDate))
                .from(systemUserAuthority)
                .join(user).on(user.userCode.eq(systemUserAuthority.userCode).and(user.isActive.isTrue()))
                .join(nodeBusiness).on(nodeBusiness.code.eq(systemUserAuthority.responsibilityOptionCode))
                .join(authority).on(authority.responsibilityCode.eq(systemUserAuthority.responsibilityCode)
                        .and(authority.useFlag.eq("Y"))
                        .and(authority.roleCode.in(USER_INFORMATION_ROLE_CODES)))
                .join(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .leftJoin(legalEntity).on(legalEntity.code.eq(user.legalEntityCode).and(legalEntity.isActive.isTrue()))
                .leftJoin(department).on(department.code.eq(user.departmentCode).and(department.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode).and(position.isActive.isTrue()))
                .where(where(query));
    }

    private JPAQuery<?> baseCountQuery(UserAuthorityListQuery query) {
        return queryFactory
                .from(systemUserAuthority)
                .join(user).on(user.userCode.eq(systemUserAuthority.userCode).and(user.isActive.isTrue()))
                .join(nodeBusiness).on(nodeBusiness.code.eq(systemUserAuthority.responsibilityOptionCode))
                .join(authority).on(authority.responsibilityCode.eq(systemUserAuthority.responsibilityCode)
                        .and(authority.useFlag.eq("Y"))
                        .and(authority.roleCode.in(USER_INFORMATION_ROLE_CODES)))
                .join(role).on(role.code.eq(authority.roleCode).and(role.isActive.isTrue()))
                .leftJoin(legalEntity).on(legalEntity.code.eq(user.legalEntityCode).and(legalEntity.isActive.isTrue()))
                .leftJoin(department).on(department.code.eq(user.departmentCode).and(department.isActive.isTrue()))
                .leftJoin(position).on(position.code.eq(user.positionCode).and(position.isActive.isTrue()))
                .where(where(query));
    }

    private BooleanBuilder where(UserAuthorityListQuery query) {
        BooleanBuilder where = new BooleanBuilder()
                .and(systemUserAuthority.useFlag.eq("Y"));

        if (query.businessId() != null) {
            where.and(nodeBusiness.id.eq(query.businessId()));
        }
        if (StringUtils.hasText(query.userName())) {
            where.and(user.name.containsIgnoreCase(query.userName().trim()));
        }
        if (StringUtils.hasText(query.legalEntityName())) {
            where.and(legalEntity.name.containsIgnoreCase(query.legalEntityName().trim()));
        }
        if (StringUtils.hasText(query.departmentName())) {
            where.and(department.name.containsIgnoreCase(query.departmentName().trim()));
        }
        if (StringUtils.hasText(query.email())) {
            where.and(user.email.containsIgnoreCase(query.email().trim()));
        }
        if (StringUtils.hasText(query.roleCode())) {
            where.and(authority.roleCode.eq(query.roleCode().trim()));
        }
        return where;
    }

    private OrderSpecifier<?>[] toOrderSpecifiers(Sort sort) {
        List<OrderSpecifier<?>> orders = new ArrayList<>();
        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                ComparableExpressionBase<?> target = switch (order.getProperty()) {
                    case "regDtm" -> systemUserAuthority.creationDate;
                    case "userName" -> user.name;
                    case "email" -> user.email;
                    case "businessName" -> nodeBusiness.name;
                    case "positionName" -> position.name;
                    case "remarks" -> systemUserAuthority.remarks;
                    default -> null;
                };
                if (target != null) {
                    orders.add(new OrderSpecifier<>(order.isAscending() ? Order.ASC : Order.DESC, target));
                }
            }
        }

        if (orders.isEmpty()) {
            orders.add(new OrderSpecifier<>(Order.DESC, systemUserAuthority.creationDate));
        }

        orders.add(systemUserAuthority.ifUserResponsibilityId.desc());
        return orders.toArray(OrderSpecifier[]::new);
    }
}
