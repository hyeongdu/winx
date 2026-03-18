package com.lge.winx.biz.measure.coststructure.persistence.repository;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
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

    /**
     * PLAN 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     * 집계/그룹핑 없이 순수 raw 데이터만 반환한다.
     */
    public List<CostStructureMeasureData> findPlanRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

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

        if (plans.isEmpty()) return List.of();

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

        // measure 단건씩 CostStructureMeasureData 조립 (집계 없이)
        List<CostStructureMeasureData> result = new ArrayList<>();
        for (MeasurePotentialPlan p : plans) {
            NodeMeasure measure = measureMap.get(p.getNodeMeasureId());
            MeasurePotentialPlanDetail d = detailMap.get(p.getId());
            MonthlyAmounts planAmounts = toPlanAmounts(d);

            result.add(CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .accountCode(p.getMeasureAccountCode())
                    .accountName(p.getMeasureAccountName())
                    .currencyCode(measure != null ? measure.getCurrencyCode() : "KRW")
                    .planAmounts(planAmounts)
                    .actfcAmounts(MonthlyAmounts.ZERO)
                    .build());
        }
        return result;
    }

    // ── Act/FC 조회 ──────────────────────────────────────────────────────

    /**
     * ACTFC 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     * 집계/그룹핑 없이 순수 raw 데이터만 반환한다.
     */
    public List<CostStructureMeasureData> findActFcRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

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

        if (potentials.isEmpty()) return List.of();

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

        // measure 단건씩 CostStructureMeasureData 조립 (집계 없이)
        List<CostStructureMeasureData> result = new ArrayList<>();
        for (MeasurePotential pot : potentials) {
            NodeMeasure measure = measureMap.get(pot.getNodeMeasureId());
            MeasurePotentialDetail d = detailMap.get(pot.getId());
            MonthlyAmounts actfcAmounts = toActFcAmounts(d);

            result.add(CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .accountCode(pot.getMeasureAccountCode())
                    .accountName(pot.getMeasureAccountName())
                    .currencyCode(measure != null ? measure.getCurrencyCode() : "KRW")
                    .planAmounts(MonthlyAmounts.ZERO)
                    .actfcAmounts(actfcAmounts)
                    .build());
        }
        return result;
    }

    // ── BOTH 조회 ────────────────────────────────────────────────────────

    /**
     * PLAN + ACTFC 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     * 집계/그룹핑 없이 순수 raw 데이터만 반환한다.
     */
    public List<CostStructureMeasureData> findBothRows(CostStructureSearchRequest request,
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

        // accountCode 기준 순서 유지: Plan 순서 우선, 이후 Potential-only accountCode 추가
        // nodeMeasureId 기준으로 Plan/Potential 매핑 (accountCode별)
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

        final Map<Long, MeasurePotentialPlanDetail> finalPlanDetailById = planDetailById;
        final Map<Long, MeasurePotentialDetail> finalPotentialDetailById = potentialDetailById;

        List<CostStructureMeasureData> result = new ArrayList<>();

        for (Map.Entry<String, String> accountEntry : accountNameMap.entrySet()) {
            String accountCode = accountEntry.getKey();
            String accountName = accountEntry.getValue();

            Map<Long, MeasurePotentialPlan> planForAccount =
                    planByAccountAndMeasure.getOrDefault(accountCode, Map.of());
            Map<Long, MeasurePotential> potentialForAccount =
                    potentialByAccountAndMeasure.getOrDefault(accountCode, Map.of());

            // 해당 account의 모든 nodeMeasureId (Plan 순서 우선)
            Set<Long> allNodeMeasureIds = new LinkedHashSet<>();
            allNodeMeasureIds.addAll(planForAccount.keySet());
            allNodeMeasureIds.addAll(potentialForAccount.keySet());

            for (Long nodeMeasureId : allNodeMeasureIds) {
                NodeMeasure measure = measureMap.get(nodeMeasureId);

                MeasurePotentialPlan p = planForAccount.get(nodeMeasureId);
                MeasurePotentialPlanDetail pd = p != null ? finalPlanDetailById.get(p.getId()) : null;
                MonthlyAmounts planAmounts = toPlanAmounts(pd);

                MeasurePotential pot = potentialForAccount.get(nodeMeasureId);
                MeasurePotentialDetail potd = pot != null ? finalPotentialDetailById.get(pot.getId()) : null;
                MonthlyAmounts actfcAmounts = toActFcAmounts(potd);

                result.add(CostStructureMeasureData.builder()
                        .measureId(measure != null ? measure.getTrackingId() : null)
                        .measureName(measure != null ? measure.getName() : null)
                        .accountCode(accountCode)
                        .accountName(accountName)
                        .currencyCode(measure != null ? measure.getCurrencyCode() : "KRW")
                        .planAmounts(planAmounts)
                        .actfcAmounts(actfcAmounts)
                        .build());
            }
        }

        return result;
    }

    // ── 금액 변환 헬퍼 ───────────────────────────────────────────────────

    private MonthlyAmounts toPlanAmounts(MeasurePotentialPlanDetail d) {
        if (d == null) return MonthlyAmounts.ZERO;
        return new MonthlyAmounts(d.getTotalAmount(), d.getAmountJan(), d.getAmountFeb(),
                d.getAmountMar(), d.getAmountApr(), d.getAmountMay(), d.getAmountJun(),
                d.getAmountJul(), d.getAmountAug(), d.getAmountSep(),
                d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
    }

    private MonthlyAmounts toActFcAmounts(MeasurePotentialDetail d) {
        if (d == null) return MonthlyAmounts.ZERO;
        return new MonthlyAmounts(d.getTotalAmount(), d.getAmountJan(), d.getAmountFeb(),
                d.getAmountMar(), d.getAmountApr(), d.getAmountMay(), d.getAmountJun(),
                d.getAmountJul(), d.getAmountAug(), d.getAmountSep(),
                d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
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
            MonthlyAmounts amounts = toPlanAmounts(p != null ? detailMap.get(p.getId()) : null);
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
            MonthlyAmounts amounts = toActFcAmounts(pot != null ? detailMap.get(pot.getId()) : null);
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
            MonthlyAmounts planAmounts = toPlanAmounts(p != null ? finalPlanDetailMap.get(p.getId()) : null);
            MeasurePotential pot = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts actfcAmounts = toActFcAmounts(pot != null ? finalPotentialDetailMap.get(pot.getId()) : null);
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
}
