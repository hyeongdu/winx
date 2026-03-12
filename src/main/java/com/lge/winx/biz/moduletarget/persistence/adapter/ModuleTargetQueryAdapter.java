package com.lge.winx.biz.moduletarget.persistence.adapter;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;

import com.lge.winx.biz.moduletarget.persistence.entity.QModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ModuleTargetQueryAdapter implements ModuleTargetQueryPort {

    private final JPAQueryFactory queryFactory;

    @Override
    public List<ModuleTargetRow> findTargetUploadList(
            Long businessId,
            Long moduleId,
            Integer startYear,
            Integer endYear) {
        QModuleTarget moduleTarget = QModuleTarget.moduleTarget;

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
                        eqModuleId(moduleTarget, moduleId),
                        goeStartYear(moduleTarget, startYear),
                        loeEndYear(moduleTarget, endYear))
                .orderBy(nodeModule.name.asc(), moduleTarget.year.asc(), moduleTarget.id.asc())
                .fetch();

        return rows.stream()
                .map(row -> new ModuleTargetRow(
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
                        row.get(moduleTarget.amountDec)))
                .toList();
    }

    private BooleanExpression eqModuleId(QModuleTarget moduleTarget, Long moduleId) {
        return moduleId == null ? null : moduleTarget.nodeModuleId.eq(moduleId);
    }

    private BooleanExpression goeStartYear(QModuleTarget moduleTarget, Integer startYear) {
        return startYear == null ? null : moduleTarget.year.goe(startYear);
    }

    private BooleanExpression loeEndYear(QModuleTarget moduleTarget, Integer endYear) {
        return endYear == null ? null : moduleTarget.year.loe(endYear);
    }
}
