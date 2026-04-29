package com.lge.winx.content.notice.persistence.query;

import static com.lge.winx.content.notice.persistence.entity.QNotice.notice;
import static com.lge.winx.content.notice.persistence.entity.QNoticeRolePermission.noticeRolePermission;

import com.lge.winx.content.notice.application.dto.NoticeSearchCondition;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.shared.AppClock;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.JPAExpressions;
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
            if (condition.getBusinessId() != null) {
                where.and(notice.nodeBusinessId.eq(condition.getBusinessId()));
            }
            if (condition.getTitle() != null && !condition.getTitle().isBlank()) {
                where.and(notice.title.containsIgnoreCase(condition.getTitle().trim()));
            }
            if (condition.getIsActive() != null) {
                where.and(notice.isActive.eq(condition.getIsActive()));
            }
            if (condition.getKeyword() != null && !condition.getKeyword().isBlank()) {
                String kw = condition.getKeyword();
                BooleanBuilder keywordOr = new BooleanBuilder();
                keywordOr.or(notice.title.containsIgnoreCase(kw));
                keywordOr.or(notice.content.containsIgnoreCase(kw));
                if (condition.getRegIds() != null && !condition.getRegIds().isEmpty()) {
                    keywordOr.or(notice.regId.in(condition.getRegIds()));
                }
                where.and(keywordOr);
            }
            if (condition.isFilterByDate()) {
                var today = AppClock.today();
                where.and(notice.startDate.loe(today));
                where.and(notice.endDate.goe(today));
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

    public List<Notice> findTop3ByBusinessId(Long businessId, String userRoleCode, boolean filterByDate) {
        BooleanBuilder where = new BooleanBuilder();
        where.and(notice.isActive.eq(true));
        where.and(notice.nodeBusinessId.eq(businessId));

        // isAllRole=true 이면 누구나 조회 가능
        // isAllRole=false 이면 role_permission에 사용자 roleCode가 있는 경우만 조회
        if (userRoleCode != null) {
            where.and(
                notice.isAllRole.eq(true).or(
                    notice.isAllRole.eq(false).and(
                        JPAExpressions.selectOne()
                            .from(noticeRolePermission)
                            .where(noticeRolePermission.notice.id.eq(notice.id)
                                .and(noticeRolePermission.roleCode.eq(userRoleCode)))
                            .exists()
                    )
                )
            );
        } else {
            // 권한이 없는 경우 isAllRole=true 공지만 조회
            where.and(notice.isAllRole.eq(true));
        }

        if (filterByDate) {
            var today = AppClock.today();
            where.and(notice.startDate.loe(today));
            where.and(notice.endDate.goe(today));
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
