package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureFrequencyManagementQueryAdapter implements MeasureFrequencyManagementQueryPort {

    private static final QMeasureFrequency q = QMeasureFrequency.measureFrequency;

    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;

    @Override
    public Page<MeasureFrequency> findMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureFrequencyJpaRepository.findAll(predicate(filter), pageable);
    }

    private static BooleanExpression predicate(ManagementListFilter filter) {
        BooleanExpression where = null;
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            String kw = filter.getKeyword().trim();
            BooleanExpression kwCond = q.name.containsIgnoreCase(kw).or(q.nameEn.containsIgnoreCase(kw));
            where = where != null ? where.and(kwCond) : kwCond;
        }
        if (filter.getIsActive() != null) {
            BooleanExpression cond = q.isActive.eq(filter.getIsActive());
            where = where != null ? where.and(cond) : cond;
        }
        return where != null ? where : Expressions.booleanTemplate("true");
    }
}
