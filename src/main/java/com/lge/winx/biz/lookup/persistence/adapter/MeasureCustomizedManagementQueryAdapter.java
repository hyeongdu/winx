package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureCustomized;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureCustomizedManagementQueryAdapter implements MeasureCustomizedManagementQueryPort {

    private static final QMeasureCustomized q = QMeasureCustomized.measureCustomized;

    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;

    @Override
    public Page<MeasureCustomized> findMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureCustomizedJpaRepository.findAll(predicate(filter), pageable);
    }

    private static BooleanExpression predicate(ManagementListFilter filter) {
        BooleanExpression where = null;
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            BooleanExpression cond = q.name.containsIgnoreCase(filter.getKeyword().trim());
            where = where != null ? where.and(cond) : cond;
        }
        if (filter.getIsActive() != null) {
            BooleanExpression cond = q.isActive.eq(filter.getIsActive());
            where = where != null ? where.and(cond) : cond;
        }
        return where != null ? where : Expressions.booleanTemplate("true");
    }
}
