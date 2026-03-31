package com.lge.winx.biz.measure.shared.persistence.repository.query;

import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialHistory.measurePotentialHistory;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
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

    public List<MeasurePotentialHistory> findAllByMeasurePotentialId(Long potentialId) {
        return queryFactory
                .selectFrom(measurePotentialHistory)
                .where(measurePotentialHistory.measurePotentialId.eq(potentialId))
                .orderBy(measurePotentialHistory.version.asc())
                .fetch();
    }

    /** 특정 측정·특정 버전에 캡처된 모든 Potential 이력 헤더 (계정별 1행씩). */
    public List<MeasurePotentialHistory> findAllByNodeMeasureIdAndVersion(Long nodeMeasureId, Integer version) {
        return queryFactory
                .selectFrom(measurePotentialHistory)
                .where(measurePotentialHistory.nodeMeasureId.eq(nodeMeasureId)
                        .and(measurePotentialHistory.version.eq(version)))
                .orderBy(measurePotentialHistory.measurePotentialId.asc())
                .fetch();
    }

    public List<MeasurePotentialHistory> findAllHistoryByNodeMeasureId(Long nodeMeasureId) {
        return queryFactory
                .selectFrom(measurePotentialHistory)
                .where(measurePotentialHistory.nodeMeasureId.eq(nodeMeasureId))
                .orderBy(measurePotentialHistory.version.desc())
                .fetch();
    }

    public Page<MeasurePotentialHistory> findHistoryByMeasurePotentialIds(Collection<Long> measurePotentialIds,
            Pageable pageable) {

        List<MeasurePotentialHistory> content = queryFactory
                .selectFrom(measurePotentialHistory)
                .where(measurePotentialHistory.measurePotentialId.in(measurePotentialIds))
                .orderBy(toOrderSpecifiers(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long total = queryFactory
                .select(measurePotentialHistory.count())
                .from(measurePotentialHistory)
                .where(measurePotentialHistory.measurePotentialId.in(measurePotentialIds))
                .fetchOne();

        long totalCount = (total != null) ? total : 0L;
        return new PageImpl<>(content, pageable, totalCount);
    }

    private OrderSpecifier<?>[] toOrderSpecifiers(Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return new OrderSpecifier[] { measurePotentialHistory.version.asc() };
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
