package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAccountManagementQueryAdapter implements MeasureAccountManagementQueryPort {

    private static final QMeasureAccount q = QMeasureAccount.measureAccount;

    private final MeasureAccountJpaRepository measureAccountJpaRepository;

    @Override
    public Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        return measureAccountJpaRepository.findAll(predicate(filter), pageable);
    }

    private static BooleanExpression predicate(MeasureAccountListFilter filter) {
        BooleanExpression where = null;
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            String kw = filter.getKeyword().trim();
            BooleanExpression kwCond = q.name.containsIgnoreCase(kw).or(q.nameEn.containsIgnoreCase(kw));
            where = where != null ? where.and(kwCond) : kwCond;
        }
        if (filter.getParentCode() != null && !filter.getParentCode().isBlank()) {
            BooleanExpression cond = q.parentCode.eq(filter.getParentCode().trim());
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
        return where != null ? where : Expressions.booleanTemplate("true");
    }
}
