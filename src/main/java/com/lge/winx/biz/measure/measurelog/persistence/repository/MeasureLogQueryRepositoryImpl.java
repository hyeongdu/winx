package com.lge.winx.biz.measure.measurelog.persistence.repository;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureApprovalHistory.measureApprovalHistory;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasureLog.measureLog;

import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class MeasureLogQueryRepositoryImpl implements MeasureLogQueryRepository {

    private final JPAQueryFactory queryFactory;

    public MeasureLogQueryRepositoryImpl(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    @Override
    public Page<MeasureLog> searchMeasureLogs(Long nodeMeasureId, MeasureHistorySearchRequest request,
            Pageable pageable) {
        List<MeasureLog> content = queryFactory
                .selectFrom(measureLog)
                .where(
                        nodeMeasureIdEq(nodeMeasureId),
                        levelCodeEq(request.getMeasureLevelCode()),
                        targetCodeEq(request.getMeasureLogTargetCode()),
                        typeCodeEq(request.getMeasureLogTypeCode()),
                        dateBetween(request.getStartDate(), request.getEndDate()),
                        keywordContains(request.getKeyword()))
                .orderBy(getOrderSpecifier(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        JPAQuery<Long> countQuery = queryFactory
                .select(measureLog.count())
                .from(measureLog)
                .where(
                        nodeMeasureIdEq(nodeMeasureId),
                        levelCodeEq(request.getMeasureLevelCode()),
                        targetCodeEq(request.getMeasureLogTargetCode()),
                        typeCodeEq(request.getMeasureLogTypeCode()),
                        dateBetween(request.getStartDate(), request.getEndDate()),
                        keywordContains(request.getKeyword()));

        return PageableExecutionUtils.getPage(content, pageable, countQuery::fetchOne);
    }

    private BooleanExpression nodeMeasureIdEq(Long id) {
        return id != null ? measureLog.nodeMeasureId.eq(id) : null;
    }

    private BooleanExpression levelCodeEq(String code) {
        return code != null && !code.isEmpty() ? measureLog.measureLevelCode.eq(code) : null;
    }

    private BooleanExpression targetCodeEq(String code) {
        return code != null && !code.isEmpty() ? measureLog.measureLogTargetCode.eq(code) : null;
    }

    private BooleanExpression typeCodeEq(String code) {
        return code != null && !code.isEmpty() ? measureLog.measureLogTypeCode.eq(code) : null;
    }

    private BooleanExpression dateBetween(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null) {
            return measureLog.regDtm.between(startDate.atStartOfDay(),
                    endDate.plusDays(1).atStartOfDay().minusNanos(1));
        } else if (startDate != null) {
            return measureLog.regDtm.goe(startDate.atStartOfDay());
        } else if (endDate != null) {
            return measureLog.regDtm.loe(endDate.plusDays(1).atStartOfDay().minusNanos(1));
        }
        return null; // no filtering if dates are null
    }

    private BooleanExpression keywordContains(String keyword) {
        if (keyword == null || keyword.isEmpty()) {
            return null;
        }
        // comment는 MeasureApprovalHistory에만 존재하므로 APPROVAL 타입만 조회
        List<Long> matchedRefIds = queryFactory
                .select(measureApprovalHistory.id)
                .from(measureApprovalHistory)
                .where(measureApprovalHistory.comment.contains(keyword))
                .fetch();

        if (matchedRefIds.isEmpty()) {
            return com.querydsl.core.types.dsl.Expressions.FALSE;
        }

        return measureLog.measureLogTargetCode.eq(ComMeasureLogTargetCode.APPROVAL.getCode())
                .and(measureLog.refHistoryId.in(matchedRefIds));
    }

    private OrderSpecifier<?>[] getOrderSpecifier(Sort sort) {
        if (sort.isUnsorted()) {
            return new OrderSpecifier[] { new OrderSpecifier<>(Order.DESC, measureLog.id) };
        }

        return sort.stream()
                .map(order -> {
                    Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                    String property = order.getProperty();
                    switch (property) {
                        case "regDtm":
                            return new OrderSpecifier<>(direction, measureLog.regDtm);
                        default:
                            return new OrderSpecifier<>(direction, measureLog.id);
                    }
                })
                .toArray(OrderSpecifier[]::new);
    }
}
