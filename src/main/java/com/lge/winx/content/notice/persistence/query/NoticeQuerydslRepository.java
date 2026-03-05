package com.lge.winx.content.notice.persistence.query;

import static com.lge.winx.content.notice.persistence.entity.QNotice.notice;

import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoticeQuerydslRepository {

    private final JPAQueryFactory queryFactory;
    private final PathBuilder<Notice> noticePath = new PathBuilder<>(Notice.class, "notice");

    public Page<Notice> findAll(NoticeSearchCondition condition, Pageable pageable) {
        BooleanBuilder where = new BooleanBuilder();
        if (condition != null) {
            if (condition.getTitle() != null && !condition.getTitle().isBlank()) {
                where.and(notice.title.containsIgnoreCase(condition.getTitle().trim()));
            }
            if (condition.getIsActive() != null) {
                where.and(notice.isActive.eq(condition.getIsActive()));
            }
        }

        List<Notice> content = queryFactory
                .selectFrom(notice)
                .where(where)
                .orderBy(toOrderSpecifiers(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(notice.count())
                .from(notice)
                .where(where)
                .fetchOne();

        long totalCount = (total != null) ? total : 0L;
        return new PageImpl<>(content, pageable, totalCount);
    }

    public List<Notice> findTop3ByBusinessId(Long businessId) {
        BooleanBuilder where = new BooleanBuilder();
        where.and(notice.isActive.eq(true)); // 활성 상태인 공지만
        if (businessId != null) {
            // is_all_role이 true이거나 해당 businessId인 경우
            where.and(notice.isAllRole.eq(true).or(notice.nodeBusinessId.eq(businessId)));
        } else {
            where.and(notice.isAllRole.eq(true)); // businessId 없으면 ALL만
        }

        return queryFactory
                .selectFrom(notice)
                .where(where)
                .orderBy(notice.regDtm.desc())
                .limit(3)
                .fetch();
    }

    private OrderSpecifier<?>[] toOrderSpecifiers(Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return new OrderSpecifier[] { notice.regDtm.desc() };
        }
        return sort.stream()
                .map(this::toOrderSpecifier)
                .toArray(OrderSpecifier[]::new);
    }

    private OrderSpecifier<?> toOrderSpecifier(Sort.Order order) {
        Order direction = order.isAscending() ? Order.ASC : Order.DESC;
        return new OrderSpecifier<>(
                direction,
                noticePath.getComparable(order.getProperty(), Comparable.class));
    }
}
