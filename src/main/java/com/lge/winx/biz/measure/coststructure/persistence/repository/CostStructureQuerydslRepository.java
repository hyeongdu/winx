package com.lge.winx.biz.measure.coststructure.persistence.repository;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountRowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureItemResponse;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CostStructureQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    // ── 공통: NodeMeasure 페이징 ─────────────────────────────────────────

    public long countNodeMeasures(CostStructureSearchRequest request) {
        QNodeMeasure nm = QNodeMeasure.nodeMeasure;
        Long count = queryFactory
                .select(nm.count())
                .from(nm)
                .where(nm.nodeBusinessId.eq(request.getBusinessId())
                        .and(nm.isActive.isTrue())
                // TODO: levelCode 필터
                // TODO: accountCode 필터
                // TODO: year 필터 (detail join 필요)
                )
                .fetchOne();
        return count != null ? count : 0L;
    }

    private List<NodeMeasure> pageNodeMeasures(CostStructureSearchRequest request) {
        QNodeMeasure nm = QNodeMeasure.nodeMeasure;
        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 10;

        return queryFactory
                .selectFrom(nm)
                .where(nm.nodeBusinessId.eq(request.getBusinessId())
                        .and(nm.isActive.isTrue())
                // TODO: levelCode, accountCode, year 필터 (확정 후 추가)
                )
                .orderBy(nm.id.asc())
                .offset((long) page * size)
                .limit(size)
                .fetch();
    }

    // ── PLAN 조회 ────────────────────────────────────────────────────────

    public List<CostStructureAccountRowResponse> findPlanRows(CostStructureSearchRequest request) {
        List<NodeMeasure> measures = pageNodeMeasures(request);
        if (measures.isEmpty())
            return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        // Plan bulk 조회
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory
                .selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds).and(plan.isActive.isTrue()))
                .fetch();

        if (plans.isEmpty())
            return List.of();

        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();

        // PlanDetail bulk 조회 (1:1)
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        Map<Long, MeasurePotentialPlanDetail> detailMap = queryFactory
                .selectFrom(planDetail)
                .where(planDetail.measurePotentialPlanId.in(planIds))
                .fetch()
                .stream()
                .collect(Collectors.toMap(
                        MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));

        return buildAccountRows(plans, detailMap, measureMap,
                MeasurePotentialPlan::getMeasureAccountCode,
                MeasurePotentialPlan::getMeasureAccountName,
                MeasurePotentialPlan::getNodeMeasureId,
                MeasurePotentialPlan::getId,
                this::toPlanAmounts);
    }

    // ── Act/FC 조회 ──────────────────────────────────────────────────────

    public List<CostStructureAccountRowResponse> findActFcRows(CostStructureSearchRequest request) {
        List<NodeMeasure> measures = pageNodeMeasures(request);
        if (measures.isEmpty())
            return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        // Potential bulk 조회
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory
                .selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds).and(potential.isActive.isTrue()))
                .fetch();

        if (potentials.isEmpty())
            return List.of();

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();

        // PotentialDetail bulk 조회 (1:1)
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        Map<Long, MeasurePotentialDetail> detailMap = queryFactory
                .selectFrom(potentialDetail)
                .where(potentialDetail.measurePotentialId.in(potentialIds))
                .fetch()
                .stream()
                .collect(Collectors.toMap(
                        MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));

        return buildAccountRows(potentials, detailMap, measureMap,
                MeasurePotential::getMeasureAccountCode,
                MeasurePotential::getMeasureAccountName,
                MeasurePotential::getNodeMeasureId,
                MeasurePotential::getId,
                this::toActFcAmounts);
    }

    // ── BOTH 조회 ────────────────────────────────────────────────────────

    public List<CostStructureAccountRowResponse> findBothRows(CostStructureSearchRequest request) {
        List<CostStructureAccountRowResponse> planRows = findPlanRows(request);
        List<CostStructureAccountRowResponse> actFcRows = findActFcRows(request);

        // accountCode 기준으로 순서 유지하며 병합 (Plan 순서 우선)
        Map<String, CostStructureAccountRowResponse> mergedMap = new LinkedHashMap<>();
        for (CostStructureAccountRowResponse row : planRows) {
            mergedMap.put(row.getAccountCode(), row);
        }

        for (CostStructureAccountRowResponse actRow : actFcRows) {
            mergedMap.merge(actRow.getAccountCode(), actRow, (existing, incoming) -> {
                // 같은 accountCode → items 합치고 소계 재계산
                List<CostStructureItemResponse> mergedItems = new ArrayList<>();
                mergedItems.addAll(existing.getItems());
                mergedItems.addAll(incoming.getItems());
                MonthlyAmounts subtotal = calcSubtotal(mergedItems);
                return CostStructureAccountRowResponse.builder()
                        .accountCode(existing.getAccountCode())
                        .accountName(existing.getAccountName())
                        .totalAmount(subtotal.total())
                        .amountJan(subtotal.jan()).amountFeb(subtotal.feb())
                        .amountMar(subtotal.mar()).amountApr(subtotal.apr())
                        .amountMay(subtotal.may()).amountJun(subtotal.jun())
                        .amountJul(subtotal.jul()).amountAug(subtotal.aug())
                        .amountSep(subtotal.sep()).amountOct(subtotal.oct())
                        .amountNov(subtotal.nov()).amountDec(subtotal.dec())
                        .items(mergedItems)
                        .build();
            });
        }

        return new ArrayList<>(mergedMap.values());
    }

    // ── 공통 조립 ────────────────────────────────────────────────────────

    /**
     * Potential(Plan / ActFC) 목록을 accountCode 기준으로 그룹핑하여
     * CostStructureAccountRowResponse 목록을 조립한다.
     */
    private <P, D> List<CostStructureAccountRowResponse> buildAccountRows(
            List<P> potentials,
            Map<Long, D> detailMap,
            Map<Long, NodeMeasure> measureMap,
            java.util.function.Function<P, String> accountCodeFn,
            java.util.function.Function<P, String> accountNameFn,
            java.util.function.Function<P, Long> measureIdFn,
            java.util.function.Function<P, Long> potentialIdFn,
            java.util.function.BiFunction<P, D, MonthlyAmounts> amountFn) {

        // accountCode 기준으로 순서 유지하며 그룹핑
        Map<String, List<P>> byAccount = new LinkedHashMap<>();
        for (P p : potentials) {
            byAccount.computeIfAbsent(accountCodeFn.apply(p), k -> new ArrayList<>()).add(p);
        }

        List<CostStructureAccountRowResponse> rows = new ArrayList<>();
        int[] no = { 1 }; // 순번 (람다에서 사용하기 위해 배열로)

        for (Map.Entry<String, List<P>> entry : byAccount.entrySet()) {
            List<P> group = entry.getValue();

            List<CostStructureItemResponse> items = group.stream()
                    .map(p -> {
                        NodeMeasure measure = measureMap.get(measureIdFn.apply(p));
                        D detail = detailMap.get(potentialIdFn.apply(p));
                        MonthlyAmounts amounts = amountFn.apply(p, detail);
                        return CostStructureItemResponse.builder()
                                .no(no[0]++)
                                .measureId(measure != null ? measure.getTrackingId() : null)
                                .currency(null) // TODO: Currency 정보 연동
                                .unit(null) // TODO: 단위 정보 연동
                                .totalAmount(amounts.total())
                                .amountJan(amounts.jan()).amountFeb(amounts.feb())
                                .amountMar(amounts.mar()).amountApr(amounts.apr())
                                .amountMay(amounts.may()).amountJun(amounts.jun())
                                .amountJul(amounts.jul()).amountAug(amounts.aug())
                                .amountSep(amounts.sep()).amountOct(amounts.oct())
                                .amountNov(amounts.nov()).amountDec(amounts.dec())
                                .build();
                    })
                    .toList();

            // 소계 계산
            MonthlyAmounts subtotal = calcSubtotal(items);

            rows.add(CostStructureAccountRowResponse.builder()
                    .accountCode(accountCodeFn.apply(group.get(0)))
                    .accountName(accountNameFn.apply(group.get(0)))
                    .totalAmount(subtotal.total())
                    .amountJan(subtotal.jan()).amountFeb(subtotal.feb())
                    .amountMar(subtotal.mar()).amountApr(subtotal.apr())
                    .amountMay(subtotal.may()).amountJun(subtotal.jun())
                    .amountJul(subtotal.jul()).amountAug(subtotal.aug())
                    .amountSep(subtotal.sep()).amountOct(subtotal.oct())
                    .amountNov(subtotal.nov()).amountDec(subtotal.dec())
                    .items(items)
                    .build());
        }
        return rows;
    }

    private MonthlyAmounts toPlanAmounts(MeasurePotentialPlan plan, MeasurePotentialPlanDetail d) {
        if (d == null)
            return MonthlyAmounts.ZERO;
        return new MonthlyAmounts(d.getTotalAmount(), d.getAmountJan(), d.getAmountFeb(),
                d.getAmountMar(), d.getAmountApr(), d.getAmountMay(), d.getAmountJun(),
                d.getAmountJul(), d.getAmountAug(), d.getAmountSep(),
                d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
    }

    private MonthlyAmounts toActFcAmounts(MeasurePotential potential, MeasurePotentialDetail d) {
        if (d == null)
            return MonthlyAmounts.ZERO;
        return new MonthlyAmounts(d.getTotalAmount(), d.getAmountJan(), d.getAmountFeb(),
                d.getAmountMar(), d.getAmountApr(), d.getAmountMay(), d.getAmountJun(),
                d.getAmountJul(), d.getAmountAug(), d.getAmountSep(),
                d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
    }

    private MonthlyAmounts calcSubtotal(List<CostStructureItemResponse> items) {
        return new MonthlyAmounts(
                sum(items, CostStructureItemResponse::getTotalAmount),
                sum(items, CostStructureItemResponse::getAmountJan),
                sum(items, CostStructureItemResponse::getAmountFeb),
                sum(items, CostStructureItemResponse::getAmountMar),
                sum(items, CostStructureItemResponse::getAmountApr),
                sum(items, CostStructureItemResponse::getAmountMay),
                sum(items, CostStructureItemResponse::getAmountJun),
                sum(items, CostStructureItemResponse::getAmountJul),
                sum(items, CostStructureItemResponse::getAmountAug),
                sum(items, CostStructureItemResponse::getAmountSep),
                sum(items, CostStructureItemResponse::getAmountOct),
                sum(items, CostStructureItemResponse::getAmountNov),
                sum(items, CostStructureItemResponse::getAmountDec));
    }

    private BigDecimal sum(List<CostStructureItemResponse> items,
            java.util.function.Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private record MonthlyAmounts(
            BigDecimal total, BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
            BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug, BigDecimal sep,
            BigDecimal oct, BigDecimal nov, BigDecimal dec) {

        static final MonthlyAmounts ZERO = new MonthlyAmounts(
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO);
    }
}
