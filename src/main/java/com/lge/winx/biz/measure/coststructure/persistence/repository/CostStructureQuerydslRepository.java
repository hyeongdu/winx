package com.lge.winx.biz.measure.coststructure.persistence.repository;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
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
import com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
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
     * PLAN 데이터 조회. PotentialPlan과 PotentialPlanDetail을 year 기준으로 JOIN하여
     * 해당 year 데이터가 있는 plan만 반환한다.
     */
    public List<CostStructureMeasureData> findPlanRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;

        List<Tuple> rows = queryFactory
                .select(plan, planDetail)
                .from(plan)
                .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                        .and(planDetail.year.eq(request.getYear())))
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (rows.isEmpty()) return List.of();

        return rows.stream().map(row -> {
            MeasurePotentialPlan p = row.get(plan);
            MeasurePotentialPlanDetail d = row.get(planDetail);
            NodeMeasure measure = measureMap.get(p.getNodeMeasureId());
            return CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .account2Code(p.getMeasureAccountCode())
                    .account2Name(null)
                    .account1Code(null)
                    .account1Name(null)
                    .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                    .planAmounts(toPlanAmounts(d))
                    .actfcAmounts(MonthlyAmounts.ZERO)
                    .build();
        }).toList();
    }

    // ── Act/FC 조회 ──────────────────────────────────────────────────────

    /**
     * ACTFC 데이터 조회. Potential과 PotentialDetail을 year 기준으로 JOIN하여
     * 해당 year 데이터가 있는 potential만 반환한다.
     */
    public List<CostStructureMeasureData> findActFcRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        QMeasurePotential potential = QMeasurePotential.measurePotential;
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;

        List<Tuple> rows = queryFactory
                .select(potential, potentialDetail)
                .from(potential)
                .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                        .and(potentialDetail.year.eq(request.getYear())))
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (rows.isEmpty()) return List.of();

        return rows.stream().map(row -> {
            MeasurePotential pot = row.get(potential);
            MeasurePotentialDetail d = row.get(potentialDetail);
            NodeMeasure measure = measureMap.get(pot.getNodeMeasureId());
            return CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .account2Code(pot.getMeasureAccountCode())
                    .account2Name(null)
                    .account1Code(null)
                    .account1Name(null)
                    .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                    .planAmounts(MonthlyAmounts.ZERO)
                    .actfcAmounts(toActFcAmounts(d))
                    .build();
        }).toList();
    }

    // ── BOTH 조회 ────────────────────────────────────────────────────────

    /**
     * PLAN + ACTFC 데이터 조회. 각각 Detail과 year 기준으로 JOIN하여 해당 year 데이터가 있는
     * plan/potential만 대상으로 삼고, measureId + accountCode 기준으로 매칭하여 row를 구성한다.
     */
    public List<CostStructureMeasureData> findBothRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;

        List<Tuple> planRows = queryFactory
                .select(plan, planDetail)
                .from(plan)
                .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                        .and(planDetail.year.eq(request.getYear())))
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        QMeasurePotential potential = QMeasurePotential.measurePotential;
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;

        List<Tuple> actfcRows = queryFactory
                .select(potential, potentialDetail)
                .from(potential)
                .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                        .and(potentialDetail.year.eq(request.getYear())))
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        // measureId + accountCode → actfc Tuple 매핑
        Map<Long, Map<String, Tuple>> actfcByMeasureAndCode = actfcRows.stream()
                .collect(Collectors.groupingBy(
                        row -> row.get(potential).getNodeMeasureId(),
                        Collectors.toMap(
                                row -> row.get(potential).getMeasureAccountCode(),
                                row -> row,
                                (a, b) -> a)
                ));

        List<CostStructureMeasureData> result = new ArrayList<>();
        Set<String> matchedActfcKeys = new HashSet<>(); // "measureId:accountCode"

        // Plan 기준으로 순회 → measure당 복수 plan 모두 처리
        for (Tuple planRow : planRows) {
            MeasurePotentialPlan p = planRow.get(plan);
            MeasurePotentialPlanDetail pd = planRow.get(planDetail);
            NodeMeasure measure = measureMap.get(p.getNodeMeasureId());
            String planAccountCode = p.getMeasureAccountCode();

            // 같은 measure, 같은 accountCode의 actfc 매칭
            Tuple matchedActfc = actfcByMeasureAndCode
                    .getOrDefault(p.getNodeMeasureId(), Map.of())
                    .get(planAccountCode);

            MonthlyAmounts actfcAmounts = MonthlyAmounts.ZERO;
            if (matchedActfc != null) {
                actfcAmounts = toActFcAmounts(matchedActfc.get(potentialDetail));
                matchedActfcKeys.add(p.getNodeMeasureId() + ":" + planAccountCode);
            }

            result.add(CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .account2Code(planAccountCode)
                    .account2Name(null)
                    .account1Code(null)
                    .account1Name(null)
                    .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                    .planAmounts(toPlanAmounts(pd))
                    .actfcAmounts(actfcAmounts)
                    .build());
        }

        // Plan에 매칭되지 않은 actfc → actfc-only row 추가
        for (Tuple actfcRow : actfcRows) {
            MeasurePotential pot = actfcRow.get(potential);
            String key = pot.getNodeMeasureId() + ":" + pot.getMeasureAccountCode();
            if (!matchedActfcKeys.contains(key)) {
                NodeMeasure measure = measureMap.get(pot.getNodeMeasureId());
                result.add(CostStructureMeasureData.builder()
                        .measureId(measure != null ? measure.getTrackingId() : null)
                        .measureName(measure != null ? measure.getName() : null)
                        .account2Code(pot.getMeasureAccountCode())
                        .account2Name(null)
                        .account1Code(null)
                        .account1Name(null)
                        .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                        .planAmounts(MonthlyAmounts.ZERO)
                        .actfcAmounts(toActFcAmounts(actfcRow.get(potentialDetail)))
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

    // ── 계정별 Measure 목록 카운트 조회 ──────────────────────────────────

    /**
     * accountCode 기준을 NodeMeasure가 아닌 PotentialPlan / Potential 테이블에서 필터링한다.
     * getCostStructure 집계 시 사용하는 accountCode와 동일한 기준을 적용하기 위함.
     */
    public long countAccountItems(CostStructureAccountRequest request, List<Long> initiativeIds) {
        List<Long> validMeasureIds = fetchValidMeasureIds(request.getBusinessId(), initiativeIds);
        if (validMeasureIds.isEmpty()) return 0L;

        CostStructureSearchRequest.DisplayType displayType =
                request.getDisplayType() != null ? request.getDisplayType() : CostStructureSearchRequest.DisplayType.PLAN;

        return switch (displayType) {
            case PLAN -> {
                QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
                QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
                Long count = queryFactory.select(plan.nodeMeasureId.countDistinct())
                        .from(plan)
                        .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                                .and(planDetail.year.eq(request.getYear())))
                        .where(plan.nodeMeasureId.in(validMeasureIds)
                                .and(plan.isActive.isTrue())
                                .and(plan.measureAccountCode.eq(request.getAccountCode())))
                        .fetchOne();
                yield count != null ? count : 0L;
            }
            case ACTFC -> {
                QMeasurePotential potential = QMeasurePotential.measurePotential;
                QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
                Long count = queryFactory.select(potential.nodeMeasureId.countDistinct())
                        .from(potential)
                        .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                                .and(potentialDetail.year.eq(request.getYear())))
                        .where(potential.nodeMeasureId.in(validMeasureIds)
                                .and(potential.isActive.isTrue())
                                .and(potential.measureAccountCode.eq(request.getAccountCode())))
                        .fetchOne();
                yield count != null ? count : 0L;
            }
            case BOTH -> {
                Set<Long> ids = new HashSet<>(fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode(), request.getYear()));
                ids.addAll(fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode(), request.getYear()));
                yield (long) ids.size();
            }
        };
    }

    // ── 계정별 Measure 목록 조회 ─────────────────────────────────────────

    /**
     * PotentialPlan / Potential 테이블의 measureAccountCode 기준으로 매칭되는 Measure를 조회한다.
     * NodeMeasure.measureAccountCode가 아닌 Plan/Potential의 accountCode 기준으로 필터링해야
     * getCostStructure 집계 결과와 동일한 기준의 드릴다운이 가능하다.
     */
    public List<CostStructureMeasureData> findAccountItems(CostStructureAccountRequest request,
            List<Long> initiativeIds) {
        CostStructureSearchRequest.DisplayType displayType =
                request.getDisplayType() != null ? request.getDisplayType() : CostStructureSearchRequest.DisplayType.PLAN;

        List<Long> validMeasureIds = fetchValidMeasureIds(request.getBusinessId(), initiativeIds);
        if (validMeasureIds.isEmpty()) return List.of();

        // Plan/Potential의 measureAccountCode 기준으로 매칭되는 nodeMeasureId 조회 (year 포함)
        List<Long> matchingMeasureIds = switch (displayType) {
            case PLAN -> fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode(), request.getYear());
            case ACTFC -> fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode(), request.getYear());
            case BOTH -> {
                Set<Long> ids = new HashSet<>(fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode(), request.getYear()));
                ids.addAll(fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode(), request.getYear()));
                yield new ArrayList<>(ids);
            }
        };

        if (matchingMeasureIds.isEmpty()) return List.of();

        // 페이징 (Java 정렬 후 슬라이싱)
        List<Long> pagedMeasureIds = matchingMeasureIds.stream()
                .sorted()
                .skip((long) request.getPage() * request.getSize())
                .limit(request.getSize())
                .toList();

        if (pagedMeasureIds.isEmpty()) return List.of();

        QNodeMeasure nm = QNodeMeasure.nodeMeasure;
        List<NodeMeasure> pagedMeasures = queryFactory
                .selectFrom(nm)
                .where(nm.id.in(pagedMeasureIds))
                .orderBy(nm.id.asc())
                .fetch();

        if (pagedMeasures.isEmpty()) return List.of();

        Map<Long, NodeMeasure> measureMap = pagedMeasures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        return switch (displayType) {
            case PLAN -> buildAccountPlanItems(request, pagedMeasureIds, measureMap);
            case ACTFC -> buildAccountActFcItems(request, pagedMeasureIds, measureMap);
            case BOTH -> buildAccountBothItems(request, pagedMeasureIds, measureMap);
        };
    }

    // ── accountCode 기반 nodeMeasureId 조회 헬퍼 ─────────────────────────

    private List<Long> fetchValidMeasureIds(Long businessId, List<Long> initiativeIds) {
        QNodeMeasure nm = QNodeMeasure.nodeMeasure;
        var condition = nm.nodeBusinessId.eq(businessId)
                .and(nm.isActive.isTrue())
                .and(nm.measureLevelCode.in(MeasureLevelCode.IL2.getCode(),
                                            MeasureLevelCode.IL3.getCode(),
                                            MeasureLevelCode.IL4.getCode()))
                .and(nm.measureStatusCode.in(ComMeasureStatusCode.START.getCode(),
                                             ComMeasureStatusCode.COMPLETED.getCode()));
        if (initiativeIds != null) {
            condition = condition.and(nm.nodeInitiativeId.in(initiativeIds));
        }
        return queryFactory.select(nm.id).from(nm).where(condition).fetch();
    }

    private List<Long> fetchMeasureIdsByPlanAccountCode(List<Long> measureIds, String accountCode, Integer year) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        return queryFactory.select(plan.nodeMeasureId).distinct()
                .from(plan)
                .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                        .and(planDetail.year.eq(year)))
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(accountCode)))
                .fetch();
    }

    private List<Long> fetchMeasureIdsByActFcAccountCode(List<Long> measureIds, String accountCode, Integer year) {
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        return queryFactory.select(potential.nodeMeasureId).distinct()
                .from(potential)
                .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                        .and(potentialDetail.year.eq(year)))
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(accountCode)))
                .fetch();
    }

    private List<CostStructureMeasureData> buildAccountPlanItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;

        List<Tuple> rows = queryFactory
                .select(plan, planDetail)
                .from(plan)
                .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                        .and(planDetail.year.eq(request.getYear())))
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(request.getAccountCode())))
                .fetch();

        return rows.stream().map(row -> {
            MeasurePotentialPlan p = row.get(plan);
            NodeMeasure measure = measureMap.get(p.getNodeMeasureId());
            return buildMeasureData(measure, request.getAccountCode(), null,
                    toPlanAmounts(row.get(planDetail)), MonthlyAmounts.ZERO);
        }).toList();
    }

    private List<CostStructureMeasureData> buildAccountActFcItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;

        List<Tuple> rows = queryFactory
                .select(potential, potentialDetail)
                .from(potential)
                .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                        .and(potentialDetail.year.eq(request.getYear())))
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(request.getAccountCode())))
                .fetch();

        return rows.stream().map(row -> {
            MeasurePotential pot = row.get(potential);
            NodeMeasure measure = measureMap.get(pot.getNodeMeasureId());
            return buildMeasureData(measure, request.getAccountCode(), null,
                    MonthlyAmounts.ZERO, toActFcAmounts(row.get(potentialDetail)));
        }).toList();
    }

    private List<CostStructureMeasureData> buildAccountBothItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;

        Map<Long, Tuple> planByMeasureId = queryFactory
                .select(plan, planDetail)
                .from(plan)
                .join(planDetail).on(planDetail.measurePotentialPlanId.eq(plan.id)
                        .and(planDetail.year.eq(request.getYear())))
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(request.getAccountCode())))
                .fetch().stream()
                .collect(Collectors.toMap(
                        row -> row.get(plan).getNodeMeasureId(), row -> row, (a, b) -> a));

        QMeasurePotential potential = QMeasurePotential.measurePotential;
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;

        Map<Long, Tuple> potentialByMeasureId = queryFactory
                .select(potential, potentialDetail)
                .from(potential)
                .join(potentialDetail).on(potentialDetail.measurePotentialId.eq(potential.id)
                        .and(potentialDetail.year.eq(request.getYear())))
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(request.getAccountCode())))
                .fetch().stream()
                .collect(Collectors.toMap(
                        row -> row.get(potential).getNodeMeasureId(), row -> row, (a, b) -> a));

        return measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            Tuple planRow = planByMeasureId.get(nodeMeasureId);
            Tuple potRow = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts planAmounts = planRow != null ? toPlanAmounts(planRow.get(planDetail)) : MonthlyAmounts.ZERO;
            MonthlyAmounts actfcAmounts = potRow != null ? toActFcAmounts(potRow.get(potentialDetail)) : MonthlyAmounts.ZERO;
            return buildMeasureData(measure, request.getAccountCode(), null, planAmounts, actfcAmounts);
        }).toList();
    }

    private CostStructureMeasureData buildMeasureData(NodeMeasure measure, String account2Code,
            String account2Name, MonthlyAmounts planAmounts, MonthlyAmounts actfcAmounts) {
        return CostStructureMeasureData.builder()
                .measureId(measure != null ? measure.getTrackingId() : null)
                .measureName(measure != null ? measure.getName() : null)
                .account2Code(account2Code)
                .account2Name(account2Name)
                .account1Code(null)
                .account1Name(null)
                .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                .planAmounts(planAmounts)
                .actfcAmounts(actfcAmounts)
                .build();
    }
}
