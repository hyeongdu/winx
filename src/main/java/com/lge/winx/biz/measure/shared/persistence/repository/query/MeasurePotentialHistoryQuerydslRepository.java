package com.lge.winx.biz.measure.shared.persistence.repository.query;

import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialHistory.measurePotentialHistory;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetailHistory.measurePotentialDetailHistory;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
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
public class MeasurePotentialHistoryQuerydslRepository {

    private final JPAQueryFactory queryFactory;
    private final PathBuilder<MeasurePotentialHistory> historyPath = new PathBuilder<>(MeasurePotentialHistory.class,
            "measurePotentialHistory");

    public Page<Tuple> findHistoryWithDetailByMeasurePotentialIds(Collection<Long> measurePotentialIds,
            Pageable pageable) {

        List<Tuple> content = queryFactory
                .select(measurePotentialHistory, measurePotentialDetailHistory)
                .from(measurePotentialHistory)
                .leftJoin(measurePotentialDetailHistory)
                .on(measurePotentialDetailHistory.measurePotentialHistoryId.eq(measurePotentialHistory.id))
                .where(measurePotentialHistory.measurePotentialId.in(measurePotentialIds))
                .orderBy(toOrderSpecifiers(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(measurePotentialHistory.count())
                .from(measurePotentialHistory)
                .leftJoin(measurePotentialDetailHistory)
                .on(measurePotentialDetailHistory.measurePotentialHistoryId.eq(measurePotentialHistory.id))
                .where(measurePotentialHistory.measurePotentialId.in(measurePotentialIds))
                .fetchOne();

        long totalCount = (total != null) ? total : 0L;
        return new PageImpl<>(content, pageable, totalCount);
    }

    private OrderSpecifier<?>[] toOrderSpecifiers(Sort sort) {
        if (sort == null || sort.isUnsorted()) { // default sort by version desc or regDtm desc
            return new OrderSpecifier[] { measurePotentialHistory.regDtm.desc() };
        }
        return sort.stream()
                .map(this::toOrderSpecifier)
                .toArray(OrderSpecifier[]::new);
    }

    private OrderSpecifier<?> toOrderSpecifier(Sort.Order order) {
        Order direction = order.isAscending() ? Order.ASC : Order.DESC;
        return new OrderSpecifier<>(
                direction,
                historyPath.getComparable(order.getProperty(), Comparable.class));
    }
}
