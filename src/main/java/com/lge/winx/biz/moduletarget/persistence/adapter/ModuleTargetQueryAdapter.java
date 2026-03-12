package com.lge.winx.biz.moduletarget.persistence.adapter;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;

import com.lge.winx.biz.moduletarget.persistence.entity.QModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ModuleTargetQueryAdapter implements ModuleTargetQueryPort {

    private static final QModuleTarget moduleTarget = QModuleTarget.moduleTarget;

    private final JPAQueryFactory queryFactory;

    @Override
    public List<ModuleTargetRow> findTargetUploadList(
            Long businessId,
            Long moduleId,
            Integer startYear,
            Integer endYear) {
        List<Tuple> rows = queryFactory
                .select(
                        moduleTarget.id,
                        moduleTarget.nodeModuleId,
                        nodeModule.name,
                        moduleTarget.year,
                        moduleTarget.currencyCode,
                        moduleTarget.totalAmount,
                        moduleTarget.amountJan,
                        moduleTarget.amountFeb,
                        moduleTarget.amountMar,
                        moduleTarget.amountApr,
                        moduleTarget.amountMay,
                        moduleTarget.amountJun,
                        moduleTarget.amountJul,
                        moduleTarget.amountAug,
                        moduleTarget.amountSep,
                        moduleTarget.amountOct,
                        moduleTarget.amountNov,
                        moduleTarget.amountDec)
                .from(moduleTarget)
                .join(nodeModule).on(nodeModule.id.eq(moduleTarget.nodeModuleId))
                .where(
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.isActive.isTrue(),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse(),
                        eqModuleId(moduleId),
                        goeStartYear(startYear),
                        loeEndYear(endYear))
                .orderBy(nodeModule.name.asc(), moduleTarget.year.asc(), moduleTarget.id.asc())
                .fetch();

        return rows.stream()
                .map(this::toModuleTargetRow)
                .toList();
    }

    @Override
    public Optional<ModuleTargetRow> findTargetUploadDetail(Long businessId, Long targetId) {
        Tuple row = queryFactory
                .select(
                        moduleTarget.id,
                        moduleTarget.nodeModuleId,
                        nodeModule.name,
                        moduleTarget.year,
                        moduleTarget.currencyCode,
                        moduleTarget.totalAmount,
                        moduleTarget.amountJan,
                        moduleTarget.amountFeb,
                        moduleTarget.amountMar,
                        moduleTarget.amountApr,
                        moduleTarget.amountMay,
                        moduleTarget.amountJun,
                        moduleTarget.amountJul,
                        moduleTarget.amountAug,
                        moduleTarget.amountSep,
                        moduleTarget.amountOct,
                        moduleTarget.amountNov,
                        moduleTarget.amountDec)
                .from(moduleTarget)
                .join(nodeModule).on(nodeModule.id.eq(moduleTarget.nodeModuleId))
                .where(
                        moduleTarget.id.eq(targetId),
                        moduleTarget.nodeBusinessId.eq(businessId),
                        moduleTarget.isActive.isTrue(),
                        nodeModule.isActive.isTrue(),
                        nodeModule.isTmp.isFalse())
                .fetchOne();

        return Optional.ofNullable(row)
                .map(this::toModuleTargetRow);
    }

    private ModuleTargetRow toModuleTargetRow(Tuple row) {
        return new ModuleTargetRow(
                row.get(moduleTarget.id),
                row.get(moduleTarget.nodeModuleId),
                row.get(nodeModule.name),
                row.get(moduleTarget.year),
                row.get(moduleTarget.currencyCode),
                row.get(moduleTarget.totalAmount),
                row.get(moduleTarget.amountJan),
                row.get(moduleTarget.amountFeb),
                row.get(moduleTarget.amountMar),
                row.get(moduleTarget.amountApr),
                row.get(moduleTarget.amountMay),
                row.get(moduleTarget.amountJun),
                row.get(moduleTarget.amountJul),
                row.get(moduleTarget.amountAug),
                row.get(moduleTarget.amountSep),
                row.get(moduleTarget.amountOct),
                row.get(moduleTarget.amountNov),
                row.get(moduleTarget.amountDec));
    }

    private BooleanExpression eqModuleId(Long moduleId) {
        return moduleId == null ? null : moduleTarget.nodeModuleId.eq(moduleId);
    }

    private BooleanExpression goeStartYear(Integer startYear) {
        return startYear == null ? null : moduleTarget.year.goe(startYear);
    }

    private BooleanExpression loeEndYear(Integer endYear) {
        return endYear == null ? null : moduleTarget.year.loe(endYear);
    }
}
