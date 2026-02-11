package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTypeManagementQueryAdapter implements MeasureTypeManagementQueryPort {

    private static final QMeasureType q = QMeasureType.measureType;

    private final MeasureTypeJpaRepository measureTypeJpaRepository;

    @Override
    public Page<MeasureType> findMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable) {
        return measureTypeJpaRepository.findAll(predicate(filter), pageable);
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
