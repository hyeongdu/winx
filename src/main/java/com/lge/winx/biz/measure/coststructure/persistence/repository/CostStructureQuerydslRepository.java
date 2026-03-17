package com.lge.winx.biz.measure.coststructure.persistence.repository;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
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
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CostStructureQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    // ── 공통: NodeMeasure 전체 조회 ──────────────────────────────────────

    private List<NodeMeasure> fetchAllNodeMeasures(Long businessId,
            List<Long> initiativeIds) {
        QNodeMeasure nm = QNodeMeasure.nodeMeasure;

        var condition = nm.nodeBusinessId.eq(businessId)
                .and(nm.isActive.isTrue())
                .and(nm.measureLevelCode.in(MeasureLevelCode.IL2.getCode(),
                                            MeasureLevelCode.IL3.getCode(),
                                            MeasureLevelCode.IL4.getCode())
                )
                .and(nm.measureStatusCode.in(ComMeasureStatusCode.START.getCode(),
                                             ComMeasureStatusCode.COMPLETED.getCode())
                );

        if (initiativeIds != null) {
            condition = condition.and(nm.nodeInitiativeId.in(initiativeIds));
        }

        return queryFactory
                .selectFrom(nm)
                .where(condition)
                .orderBy(nm.id.asc())
                .fetch();
    }

    // ── PLAN 조회 ────────────────────────────────────────────────────────

    public List<CostStructureAccountRowResponse> findPlanRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty())
            return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        // Plan bulk 조회
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory
                .selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (plans.isEmpty())
            return List.of();

        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();

        // PlanDetail bulk 조회 (연도 필터 적용)
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        Map<Long, MeasurePotentialPlanDetail> detailMap = queryFactory
                .selectFrom(planDetail)
                .where(planDetail.measurePotentialPlanId.in(planIds)
                        .and(planDetail.year.eq(request.getYear())))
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

    public List<CostStructureAccountRowResponse> findActFcRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty())
            return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        // Potential bulk 조회
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory
                .selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (potentials.isEmpty())
            return List.of();

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();

        // PotentialDetail bulk 조회 (연도 필터 적용)
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        Map<Long, MeasurePotentialDetail> detailMap = queryFactory
                .selectFrom(potentialDetail)
                .where(potentialDetail.measurePotentialId.in(potentialIds)
                        .and(potentialDetail.year.eq(request.getYear())))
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

    public List<CostStructureAccountRowResponse> findBothRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        // Plan 데이터 조회
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory
                .selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        Map<Long, MeasurePotentialPlanDetail> planDetailById = Map.of();
        if (!plans.isEmpty()) {
            List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
            QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
            planDetailById = queryFactory.selectFrom(planDetail)
                    .where(planDetail.measurePotentialPlanId.in(planIds)
                            .and(planDetail.year.eq(request.getYear())))
                    .fetch().stream()
                    .collect(Collectors.toMap(MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));
        }

        // ActFc 데이터 조회
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory
                .selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        Map<Long, MeasurePotentialDetail> potentialDetailById = Map.of();
        if (!potentials.isEmpty()) {
            List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
            QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
            potentialDetailById = queryFactory.selectFrom(potentialDetail)
                    .where(potentialDetail.measurePotentialId.in(potentialIds)
                            .and(potentialDetail.year.eq(request.getYear())))
                    .fetch().stream()
                    .collect(Collectors.toMap(MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));
        }

        if (plans.isEmpty() && potentials.isEmpty()) return List.of();

        // accountCode 기준 그룹핑: accountCode → (nodeMeasureId → Plan/Potential)
        // Plan 우선, 그 다음 Potential-only accountCode 추가
        Map<String, String> accountNameMap = new LinkedHashMap<>();
        Map<String, Map<Long, MeasurePotentialPlan>> planByAccountAndMeasure = new LinkedHashMap<>();
        for (MeasurePotentialPlan p : plans) {
            accountNameMap.putIfAbsent(p.getMeasureAccountCode(), p.getMeasureAccountName());
            planByAccountAndMeasure
                    .computeIfAbsent(p.getMeasureAccountCode(), k -> new LinkedHashMap<>())
                    .putIfAbsent(p.getNodeMeasureId(), p);
        }

        Map<String, Map<Long, MeasurePotential>> potentialByAccountAndMeasure = new LinkedHashMap<>();
        for (MeasurePotential p : potentials) {
            accountNameMap.putIfAbsent(p.getMeasureAccountCode(), p.getMeasureAccountName());
            potentialByAccountAndMeasure
                    .computeIfAbsent(p.getMeasureAccountCode(), k -> new LinkedHashMap<>())
                    .putIfAbsent(p.getNodeMeasureId(), p);
        }

        List<CostStructureAccountRowResponse> result = new ArrayList<>();
        int[] no = {1};

        for (Map.Entry<String, String> accountEntry : accountNameMap.entrySet()) {
            String accountCode = accountEntry.getKey();
            String accountName = accountEntry.getValue();

            Map<Long, MeasurePotentialPlan> planForAccount = planByAccountAndMeasure.getOrDefault(accountCode, Map.of());
            Map<Long, MeasurePotential> potentialForAccount = potentialByAccountAndMeasure.getOrDefault(accountCode, Map.of());

            // 해당 account의 모든 nodeMeasureId (Plan 순서 우선)
            Set<Long> allNodeMeasureIds = new LinkedHashSet<>();
            allNodeMeasureIds.addAll(planForAccount.keySet());
            allNodeMeasureIds.addAll(potentialForAccount.keySet());

            List<CostStructureItemResponse> items = new ArrayList<>();
            for (Long nodeMeasureId : allNodeMeasureIds) {
                NodeMeasure measure = measureMap.get(nodeMeasureId);

                MeasurePotentialPlan p = planForAccount.get(nodeMeasureId);
                MeasurePotentialPlanDetail pd = p != null ? planDetailById.get(p.getId()) : null;
                MonthlyAmounts planAmounts = toPlanAmounts(p, pd);

                MeasurePotential pot = potentialForAccount.get(nodeMeasureId);
                MeasurePotentialDetail potd = pot != null ? potentialDetailById.get(pot.getId()) : null;
                MonthlyAmounts actfcAmounts = toActFcAmounts(pot, potd);

                items.add(CostStructureItemResponse.builder()
                        .no(no[0]++)
                        .measureId(measure != null ? measure.getTrackingId() : null)
                        .currency(null)
                        .unit(null)
                        .totalAmountPlan(planAmounts.total()).totalAmountActfc(actfcAmounts.total())
                        .amountJanPlan(planAmounts.jan()).amountJanActfc(actfcAmounts.jan())
                        .amountFebPlan(planAmounts.feb()).amountFebActfc(actfcAmounts.feb())
                        .amountMarPlan(planAmounts.mar()).amountMarActfc(actfcAmounts.mar())
                        .amountAprPlan(planAmounts.apr()).amountAprActfc(actfcAmounts.apr())
                        .amountMayPlan(planAmounts.may()).amountMayActfc(actfcAmounts.may())
                        .amountJunPlan(planAmounts.jun()).amountJunActfc(actfcAmounts.jun())
                        .amountJulPlan(planAmounts.jul()).amountJulActfc(actfcAmounts.jul())
                        .amountAugPlan(planAmounts.aug()).amountAugActfc(actfcAmounts.aug())
                        .amountSepPlan(planAmounts.sep()).amountSepActfc(actfcAmounts.sep())
                        .amountOctPlan(planAmounts.oct()).amountOctActfc(actfcAmounts.oct())
                        .amountNovPlan(planAmounts.nov()).amountNovActfc(actfcAmounts.nov())
                        .amountDecPlan(planAmounts.dec()).amountDecActfc(actfcAmounts.dec())
                        .build());
            }

            MonthlyAmounts planSubtotal = calcBothSubtotal(items, true);
            MonthlyAmounts actfcSubtotal = calcBothSubtotal(items, false);

            result.add(CostStructureAccountRowResponse.builder()
                    .accountCode(accountCode)
                    .accountName(accountName)
                    .totalAmountPlan(planSubtotal.total()).totalAmountActfc(actfcSubtotal.total())
                    .amountJanPlan(planSubtotal.jan()).amountJanActfc(actfcSubtotal.jan())
                    .amountFebPlan(planSubtotal.feb()).amountFebActfc(actfcSubtotal.feb())
                    .amountMarPlan(planSubtotal.mar()).amountMarActfc(actfcSubtotal.mar())
                    .amountAprPlan(planSubtotal.apr()).amountAprActfc(actfcSubtotal.apr())
                    .amountMayPlan(planSubtotal.may()).amountMayActfc(actfcSubtotal.may())
                    .amountJunPlan(planSubtotal.jun()).amountJunActfc(actfcSubtotal.jun())
                    .amountJulPlan(planSubtotal.jul()).amountJulActfc(actfcSubtotal.jul())
                    .amountAugPlan(planSubtotal.aug()).amountAugActfc(actfcSubtotal.aug())
                    .amountSepPlan(planSubtotal.sep()).amountSepActfc(actfcSubtotal.sep())
                    .amountOctPlan(planSubtotal.oct()).amountOctActfc(actfcSubtotal.oct())
                    .amountNovPlan(planSubtotal.nov()).amountNovActfc(actfcSubtotal.nov())
                    .amountDecPlan(planSubtotal.dec()).amountDecActfc(actfcSubtotal.dec())
                    .items(items)
                    .build());
        }

        return result;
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

    private MonthlyAmounts calcBothSubtotal(List<CostStructureItemResponse> items, boolean isPlan) {
        if (isPlan) {
            return new MonthlyAmounts(
                    sum(items, CostStructureItemResponse::getTotalAmountPlan),
                    sum(items, CostStructureItemResponse::getAmountJanPlan),
                    sum(items, CostStructureItemResponse::getAmountFebPlan),
                    sum(items, CostStructureItemResponse::getAmountMarPlan),
                    sum(items, CostStructureItemResponse::getAmountAprPlan),
                    sum(items, CostStructureItemResponse::getAmountMayPlan),
                    sum(items, CostStructureItemResponse::getAmountJunPlan),
                    sum(items, CostStructureItemResponse::getAmountJulPlan),
                    sum(items, CostStructureItemResponse::getAmountAugPlan),
                    sum(items, CostStructureItemResponse::getAmountSepPlan),
                    sum(items, CostStructureItemResponse::getAmountOctPlan),
                    sum(items, CostStructureItemResponse::getAmountNovPlan),
                    sum(items, CostStructureItemResponse::getAmountDecPlan));
        }
        return new MonthlyAmounts(
                sum(items, CostStructureItemResponse::getTotalAmountActfc),
                sum(items, CostStructureItemResponse::getAmountJanActfc),
                sum(items, CostStructureItemResponse::getAmountFebActfc),
                sum(items, CostStructureItemResponse::getAmountMarActfc),
                sum(items, CostStructureItemResponse::getAmountAprActfc),
                sum(items, CostStructureItemResponse::getAmountMayActfc),
                sum(items, CostStructureItemResponse::getAmountJunActfc),
                sum(items, CostStructureItemResponse::getAmountJulActfc),
                sum(items, CostStructureItemResponse::getAmountAugActfc),
                sum(items, CostStructureItemResponse::getAmountSepActfc),
                sum(items, CostStructureItemResponse::getAmountOctActfc),
                sum(items, CostStructureItemResponse::getAmountNovActfc),
                sum(items, CostStructureItemResponse::getAmountDecActfc));
    }

    private BigDecimal sum(List<CostStructureItemResponse> items,
            java.util.function.Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ── 계정별 Measure 목록 조회 ─────────────────────────────────────────

    public CostStructureAccountResponse findAccountItems(CostStructureAccountRequest request,
            List<Long> initiativeIds) {
        QNodeMeasure nm = QNodeMeasure.nodeMeasure;

        var condition = nm.nodeBusinessId.eq(request.getBusinessId())
                .and(nm.isActive.isTrue())
                .and(nm.measureLevelCode.in(MeasureLevelCode.IL2.getCode(),
                                            MeasureLevelCode.IL3.getCode(),
                                            MeasureLevelCode.IL4.getCode()))
                .and(nm.measureStatusCode.in(ComMeasureStatusCode.START.getCode(),
                                             ComMeasureStatusCode.COMPLETED.getCode()))
                .and(nm.measureAccountCode.eq(request.getAccountCode()));

        if (initiativeIds != null) {
            condition = condition.and(nm.nodeInitiativeId.in(initiativeIds));
        }

        long totalCount = queryFactory.select(nm.count()).from(nm).where(condition).fetchOne();
        if (totalCount == 0) {
            return CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build();
        }

        List<NodeMeasure> pagedMeasures = queryFactory
                .selectFrom(nm)
                .where(condition)
                .orderBy(nm.id.asc())
                .offset((long) request.getPage() * request.getSize())
                .limit(request.getSize())
                .fetch();

        List<Long> measureIds = pagedMeasures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = pagedMeasures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        CostStructureSearchRequest.DisplayType displayType =
                request.getDisplayType() != null ? request.getDisplayType() : CostStructureSearchRequest.DisplayType.PLAN;

        return switch (displayType) {
            case PLAN -> buildAccountPlanItems(request, measureIds, measureMap, totalCount);
            case ACTFC -> buildAccountActFcItems(request, measureIds, measureMap, totalCount);
            case BOTH -> buildAccountBothItems(request, measureIds, measureMap, totalCount);
        };
    }

    private CostStructureAccountResponse buildAccountPlanItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap, long totalCount) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory.selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue()))
                .fetch();

        if (plans.isEmpty()) {
            return CostStructureAccountResponse.builder().totalCount(totalCount).items(List.of()).build();
        }

        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        Map<Long, MeasurePotentialPlanDetail> detailMap = queryFactory.selectFrom(planDetail)
                .where(planDetail.measurePotentialPlanId.in(planIds)
                        .and(planDetail.year.eq(request.getYear())))
                .fetch().stream()
                .collect(Collectors.toMap(MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));

        Map<Long, MeasurePotentialPlan> planByMeasureId = plans.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getNodeMeasureId, p -> p, (a, b) -> a));

        List<CostStructureAccountItemResponse> items = measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotentialPlan p = planByMeasureId.get(nodeMeasureId);
            MonthlyAmounts amounts = toPlanAmounts(p, p != null ? detailMap.get(p.getId()) : null);
            return CostStructureAccountItemResponse.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .totalAmount(amounts.total())
                    .amountJan(amounts.jan()).amountFeb(amounts.feb()).amountMar(amounts.mar())
                    .amountApr(amounts.apr()).amountMay(amounts.may()).amountJun(amounts.jun())
                    .amountJul(amounts.jul()).amountAug(amounts.aug()).amountSep(amounts.sep())
                    .amountOct(amounts.oct()).amountNov(amounts.nov()).amountDec(amounts.dec())
                    .build();
        }).toList();

        return CostStructureAccountResponse.builder().totalCount(totalCount).items(items).build();
    }

    private CostStructureAccountResponse buildAccountActFcItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap, long totalCount) {
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory.selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue()))
                .fetch();

        if (potentials.isEmpty()) {
            return CostStructureAccountResponse.builder().totalCount(totalCount).items(List.of()).build();
        }

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        Map<Long, MeasurePotentialDetail> detailMap = queryFactory.selectFrom(potentialDetail)
                .where(potentialDetail.measurePotentialId.in(potentialIds)
                        .and(potentialDetail.year.eq(request.getYear())))
                .fetch().stream()
                .collect(Collectors.toMap(MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));

        Map<Long, MeasurePotential> potentialByMeasureId = potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getNodeMeasureId, p -> p, (a, b) -> a));

        List<CostStructureAccountItemResponse> items = measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotential pot = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts amounts = toActFcAmounts(pot, pot != null ? detailMap.get(pot.getId()) : null);
            return CostStructureAccountItemResponse.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .totalAmount(amounts.total())
                    .amountJan(amounts.jan()).amountFeb(amounts.feb()).amountMar(amounts.mar())
                    .amountApr(amounts.apr()).amountMay(amounts.may()).amountJun(amounts.jun())
                    .amountJul(amounts.jul()).amountAug(amounts.aug()).amountSep(amounts.sep())
                    .amountOct(amounts.oct()).amountNov(amounts.nov()).amountDec(amounts.dec())
                    .build();
        }).toList();

        return CostStructureAccountResponse.builder().totalCount(totalCount).items(items).build();
    }

    private CostStructureAccountResponse buildAccountBothItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap, long totalCount) {
        // Plan 조회
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory.selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds).and(plan.isActive.isTrue()))
                .fetch();
        Map<Long, MeasurePotentialPlan> planByMeasureId = plans.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getNodeMeasureId, p -> p, (a, b) -> a));

        // Potential 조회
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory.selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds).and(potential.isActive.isTrue()))
                .fetch();
        Map<Long, MeasurePotential> potentialByMeasureId = potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getNodeMeasureId, p -> p, (a, b) -> a));

        // Plan Detail 조회
        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
        Map<Long, MeasurePotentialPlanDetail> planDetailMap = Map.of();
        if (!planIds.isEmpty()) {
            QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
            planDetailMap = queryFactory.selectFrom(planDetail)
                    .where(planDetail.measurePotentialPlanId.in(planIds)
                            .and(planDetail.year.eq(request.getYear())))
                    .fetch().stream()
                    .collect(Collectors.toMap(MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));
        }

        // Potential Detail 조회
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        Map<Long, MeasurePotentialDetail> potentialDetailMap = Map.of();
        if (!potentialIds.isEmpty()) {
            QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
            potentialDetailMap = queryFactory.selectFrom(potentialDetail)
                    .where(potentialDetail.measurePotentialId.in(potentialIds)
                            .and(potentialDetail.year.eq(request.getYear())))
                    .fetch().stream()
                    .collect(Collectors.toMap(MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));
        }

        final Map<Long, MeasurePotentialPlanDetail> finalPlanDetailMap = planDetailMap;
        final Map<Long, MeasurePotentialDetail> finalPotentialDetailMap = potentialDetailMap;

        List<CostStructureAccountItemResponse> items = measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotentialPlan p = planByMeasureId.get(nodeMeasureId);
            MonthlyAmounts planAmounts = toPlanAmounts(p, p != null ? finalPlanDetailMap.get(p.getId()) : null);
            MeasurePotential pot = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts actfcAmounts = toActFcAmounts(pot, pot != null ? finalPotentialDetailMap.get(pot.getId()) : null);
            return CostStructureAccountItemResponse.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .totalAmountPlan(planAmounts.total()).totalAmountActfc(actfcAmounts.total())
                    .amountJanPlan(planAmounts.jan()).amountJanActfc(actfcAmounts.jan())
                    .amountFebPlan(planAmounts.feb()).amountFebActfc(actfcAmounts.feb())
                    .amountMarPlan(planAmounts.mar()).amountMarActfc(actfcAmounts.mar())
                    .amountAprPlan(planAmounts.apr()).amountAprActfc(actfcAmounts.apr())
                    .amountMayPlan(planAmounts.may()).amountMayActfc(actfcAmounts.may())
                    .amountJunPlan(planAmounts.jun()).amountJunActfc(actfcAmounts.jun())
                    .amountJulPlan(planAmounts.jul()).amountJulActfc(actfcAmounts.jul())
                    .amountAugPlan(planAmounts.aug()).amountAugActfc(actfcAmounts.aug())
                    .amountSepPlan(planAmounts.sep()).amountSepActfc(actfcAmounts.sep())
                    .amountOctPlan(planAmounts.oct()).amountOctActfc(actfcAmounts.oct())
                    .amountNovPlan(planAmounts.nov()).amountNovActfc(actfcAmounts.nov())
                    .amountDecPlan(planAmounts.dec()).amountDecActfc(actfcAmounts.dec())
                    .build();
        }).toList();

        return CostStructureAccountResponse.builder().totalCount(totalCount).items(items).build();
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
