package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAccountManagementQueryAdapter implements MeasureAccountManagementQueryPort {

    private static final String SORT_ORDER_PARENT_CHILD = "sortOrderParentChild";
    private static final QMeasureAccount q = QMeasureAccount.measureAccount;

    private final MeasureAccountJpaRepository measureAccountJpaRepository;
    private final JPAQueryFactory queryFactory;

    @Override
    public Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        boolean useParentChildSort = pageable.getSort().stream()
                .anyMatch(order -> SORT_ORDER_PARENT_CHILD.equals(order.getProperty()));
        if (useParentChildSort) {
            return findMeasureAccountForManagementWithParentChildSort(filter, pageable);
        }
        return measureAccountJpaRepository.findAll(predicate(filter), pageable);
    }

    /** 부모 sortOrder → 같은 부모 내 자식 sortOrder 순 정렬 (부모1-자식들, 부모2-자식들). level ASC로 부모(1)가 자식(2)보다 먼저 나오도록 함. */
    private Page<MeasureAccount> findMeasureAccountForManagementWithParentChildSort(
            MeasureAccountListFilter filter, Pageable pageable) {
        QMeasureAccount child = QMeasureAccount.measureAccount;
        QMeasureAccount parent = new QMeasureAccount("parent");
        BooleanExpression where = predicate(filter);
        Sort.Direction parentChildDirection = pageable.getSort().stream()
                .filter(o -> SORT_ORDER_PARENT_CHILD.equals(o.getProperty()))
                .map(Sort.Order::getDirection)
                .findFirst()
                .orElse(Sort.Direction.ASC);
        NumberExpression<Integer> parentSortKey = Expressions.numberTemplate(
                Integer.class, "COALESCE({0}, {1})", parent.sortOrder, child.sortOrder);

        List<OrderSpecifier<?>> orderSpecifiers = new ArrayList<>();
        orderSpecifiers.add(parentChildDirection.isAscending() ? parentSortKey.asc() : parentSortKey.desc());
        orderSpecifiers.add(child.level.asc()); // 같은 그룹 내 부모(level 1) → 자식(level 2)
        orderSpecifiers.add(parentChildDirection.isAscending() ? child.sortOrder.asc() : child.sortOrder.desc());
        for (Sort.Order order : pageable.getSort()) {
            if (SORT_ORDER_PARENT_CHILD.equals(order.getProperty())) {
                continue;
            }
            if ("isActive".equals(order.getProperty())) {
                orderSpecifiers.add(order.isAscending() ? child.isActive.asc() : child.isActive.desc());
            }
            if ("sortOrder".equals(order.getProperty())) {
                orderSpecifiers.add(order.isAscending() ? child.sortOrder.asc() : child.sortOrder.desc());
            }
        }

        List<MeasureAccount> content = queryFactory
                .select(child)
                .from(child)
                .leftJoin(parent).on(child.parentCode.eq(parent.code))
                .where(where)
                .orderBy(orderSpecifiers.toArray(new OrderSpecifier[0]))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(child.count())
                .from(child)
                .leftJoin(parent).on(child.parentCode.eq(parent.code))
                .where(where)
                .fetchOne();
        long totalCount = total != null ? total : 0L;
        return new PageImpl<>(content, pageable, totalCount);
    }

    @Override
    public List<MeasureAccount> findMeasureAccountForManagementAll(MeasureAccountListFilter filter) {
        QMeasureAccount child = QMeasureAccount.measureAccount;
        QMeasureAccount parent = new QMeasureAccount("parent");
        BooleanExpression where = predicate(filter);
        NumberExpression<Integer> parentSortKey = Expressions.numberTemplate(
                Integer.class, "COALESCE({0}, {1})", parent.sortOrder, child.sortOrder);
        List<OrderSpecifier<?>> orderSpecifiers = List.of(
                parentSortKey.asc(),
                child.level.asc(),
                child.sortOrder.asc(),
                child.isActive.asc());
        return queryFactory
                .select(child)
                .from(child)
                .leftJoin(parent).on(child.parentCode.eq(parent.code))
                .where(where)
                .orderBy(orderSpecifiers.toArray(new OrderSpecifier[0]))
                .fetch();
    }

    @Override
    public List<MeasureAccount> findMeasureAccountsByCodeIn(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return measureAccountJpaRepository.findAllById(codes);
    }

    private static BooleanExpression predicate(MeasureAccountListFilter filter) {
        BooleanExpression where = null;
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            String kw = filter.getKeyword().trim();
            BooleanExpression kwCond = q.name.containsIgnoreCase(kw).or(q.nameEn.containsIgnoreCase(kw));
            where = where != null ? where.and(kwCond) : kwCond;
        }
        if (filter.getParentCode() != null && !filter.getParentCode().isBlank()) {
            String parentCode = filter.getParentCode().trim();
            BooleanExpression cond = q.code.eq(parentCode).or(q.parentCode.eq(parentCode));
            where = where != null ? where.and(cond) : cond;
        }
        if (filter.getChildCode() != null && !filter.getChildCode().isBlank()) {
            BooleanExpression cond = q.code.eq(filter.getChildCode().trim());
            where = where != null ? where.and(cond) : cond;
        }
        if (filter.getIsActive() != null) {
            BooleanExpression cond = q.isActive.eq(filter.getIsActive());
            where = where != null ? where.and(cond) : cond;
        }

        BooleanExpression excludeCodesCond = q.code.notIn(MeasureAccountExcludedFromManagement.getCodes());
        where = where != null ? where.and(excludeCodesCond) : excludeCodesCond;

        return where != null ? where : Expressions.booleanTemplate("true");
    }
}
