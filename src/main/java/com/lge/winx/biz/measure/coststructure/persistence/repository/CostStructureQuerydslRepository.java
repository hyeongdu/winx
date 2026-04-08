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
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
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
     * PLAN 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     * account2Code는 MeasurePotentialPlan.measureAccountCode 기준이며,
     * account1 정보는 별도 enrichAccountInfo() 호출로 보완해야 한다.
     */
    public List<CostStructureMeasureData> findPlanRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory
                .selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (plans.isEmpty()) return List.of();

        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();

        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        Map<Long, MeasurePotentialPlanDetail> detailMap = queryFactory
                .selectFrom(planDetail)
                .where(planDetail.measurePotentialPlanId.in(planIds)
                        .and(planDetail.year.eq(request.getYear())))
                .fetch()
                .stream()
                .collect(Collectors.toMap(
                        MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));

        List<CostStructureMeasureData> result = new ArrayList<>();
        for (MeasurePotentialPlan p : plans) {
            NodeMeasure measure = measureMap.get(p.getNodeMeasureId());
            MeasurePotentialPlanDetail d = detailMap.get(p.getId());
            MonthlyAmounts planAmounts = toPlanAmounts(d);

            result.add(CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .account2Code(p.getMeasureAccountCode())
                    .account2Name(null)
                    .account1Code(null)
                    .account1Name(null)
                    .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                    .planAmounts(planAmounts)
                    .actfcAmounts(MonthlyAmounts.ZERO)
                    .build());
        }
        return result;
    }

    // ── Act/FC 조회 ──────────────────────────────────────────────────────

    /**
     * ACTFC 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     */
    public List<CostStructureMeasureData> findActFcRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();
        Map<Long, NodeMeasure> measureMap = measures.stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m));

        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory
                .selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.ne(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode())))
                .fetch();

        if (potentials.isEmpty()) return List.of();

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();

        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        Map<Long, MeasurePotentialDetail> detailMap = queryFactory
                .selectFrom(potentialDetail)
                .where(potentialDetail.measurePotentialId.in(potentialIds)
                        .and(potentialDetail.year.eq(request.getYear())))
                .fetch()
                .stream()
                .collect(Collectors.toMap(
                        MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));

        List<CostStructureMeasureData> result = new ArrayList<>();
        for (MeasurePotential pot : potentials) {
            NodeMeasure measure = measureMap.get(pot.getNodeMeasureId());
            MeasurePotentialDetail d = detailMap.get(pot.getId());
            MonthlyAmounts actfcAmounts = toActFcAmounts(d);

            result.add(CostStructureMeasureData.builder()
                    .measureId(measure != null ? measure.getTrackingId() : null)
                    .measureName(measure != null ? measure.getName() : null)
                    .account2Code(pot.getMeasureAccountCode())
                    .account2Name(null)
                    .account1Code(null)
                    .account1Name(null)
                    .currencyCode(measure != null ? measure.getCurrencyCode() : CurrencyCode.KRW.getCode())
                    .planAmounts(MonthlyAmounts.ZERO)
                    .actfcAmounts(actfcAmounts)
                    .build());
        }
        return result;
    }

    // ── BOTH 조회 ────────────────────────────────────────────────────────

    /**
     * PLAN + ACTFC 데이터를 measure 단건씩 조회하여 CostStructureMeasureData 리스트로 반환.
     */
    public List<CostStructureMeasureData> findBothRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        List<NodeMeasure> measures = fetchAllNodeMeasures(request.getBusinessId(), initiativeIds);
        if (measures.isEmpty()) return List.of();

        List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();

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

        Map<Long, MeasurePotentialPlan> planByMeasureId = plans.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getNodeMeasureId, p -> p, (a, b) -> a));
        Map<Long, MeasurePotential> potentialByMeasureId = potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getNodeMeasureId, p -> p, (a, b) -> a));

        final Map<Long, MeasurePotentialPlanDetail> finalPlanDetailById = planDetailById;
        final Map<Long, MeasurePotentialDetail> finalPotentialDetailById = potentialDetailById;

        List<CostStructureMeasureData> result = new ArrayList<>();
        for (NodeMeasure measure : measures) {
            MeasurePotentialPlan p = planByMeasureId.get(measure.getId());
            MeasurePotentialPlanDetail pd = p != null ? finalPlanDetailById.get(p.getId()) : null;
            MonthlyAmounts planAmounts = toPlanAmounts(pd);

            MeasurePotential pot = potentialByMeasureId.get(measure.getId());
            MeasurePotentialDetail potd = pot != null ? finalPotentialDetailById.get(pot.getId()) : null;
            MonthlyAmounts actfcAmounts = toActFcAmounts(potd);

            String planAccountCode = p != null ? p.getMeasureAccountCode() : null;
            String potAccountCode = pot != null ? pot.getMeasureAccountCode() : null;

            boolean differentCodes = planAccountCode != null && potAccountCode != null
                    && !planAccountCode.equals(potAccountCode);

            if (differentCodes) {
                // plan과 actfc의 accountCode가 다른 경우 → 각각 별도 row
                result.add(CostStructureMeasureData.builder()
                        .measureId(measure.getTrackingId())
                        .measureName(measure.getName())
                        .account2Code(planAccountCode)
                        .account2Name(null)
                        .account1Code(null)
                        .account1Name(null)
                        .currencyCode(measure.getCurrencyCode())
                        .planAmounts(planAmounts)
                        .actfcAmounts(MonthlyAmounts.ZERO)
                        .build());
                result.add(CostStructureMeasureData.builder()
                        .measureId(measure.getTrackingId())
                        .measureName(measure.getName())
                        .account2Code(potAccountCode)
                        .account2Name(null)
                        .account1Code(null)
                        .account1Name(null)
                        .currencyCode(measure.getCurrencyCode())
                        .planAmounts(MonthlyAmounts.ZERO)
                        .actfcAmounts(actfcAmounts)
                        .build());
            } else {
                // accountCode가 같거나 한쪽만 있는 경우 → 하나의 row로 합산
                String account2Code = planAccountCode != null ? planAccountCode : potAccountCode;
                result.add(CostStructureMeasureData.builder()
                        .measureId(measure.getTrackingId())
                        .measureName(measure.getName())
                        .account2Code(account2Code)
                        .account2Name(null)
                        .account1Code(null)
                        .account1Name(null)
                        .currencyCode(measure.getCurrencyCode())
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
                Long count = queryFactory.select(plan.nodeMeasureId.countDistinct()).from(plan)
                        .where(plan.nodeMeasureId.in(validMeasureIds)
                                .and(plan.isActive.isTrue())
                                .and(plan.measureAccountCode.eq(request.getAccountCode())))
                        .fetchOne();
                yield count != null ? count : 0L;
            }
            case ACTFC -> {
                QMeasurePotential potential = QMeasurePotential.measurePotential;
                Long count = queryFactory.select(potential.nodeMeasureId.countDistinct()).from(potential)
                        .where(potential.nodeMeasureId.in(validMeasureIds)
                                .and(potential.isActive.isTrue())
                                .and(potential.measureAccountCode.eq(request.getAccountCode())))
                        .fetchOne();
                yield count != null ? count : 0L;
            }
            case BOTH -> {
                Set<Long> ids = new HashSet<>(fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode()));
                ids.addAll(fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode()));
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

        // Plan/Potential의 measureAccountCode 기준으로 매칭되는 nodeMeasureId 조회
        List<Long> matchingMeasureIds = switch (displayType) {
            case PLAN -> fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode());
            case ACTFC -> fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode());
            case BOTH -> {
                Set<Long> ids = new HashSet<>(fetchMeasureIdsByPlanAccountCode(validMeasureIds, request.getAccountCode()));
                ids.addAll(fetchMeasureIdsByActFcAccountCode(validMeasureIds, request.getAccountCode()));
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

    private List<Long> fetchMeasureIdsByPlanAccountCode(List<Long> measureIds, String accountCode) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        return queryFactory.select(plan.nodeMeasureId).distinct().from(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(accountCode)))
                .fetch();
    }

    private List<Long> fetchMeasureIdsByActFcAccountCode(List<Long> measureIds, String accountCode) {
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        return queryFactory.select(potential.nodeMeasureId).distinct().from(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(accountCode)))
                .fetch();
    }

    private List<CostStructureMeasureData> buildAccountPlanItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory.selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(request.getAccountCode())))
                .fetch();

        if (plans.isEmpty()) {
            return List.of();
        }

        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();

        QMeasurePotentialPlanDetail planDetail = QMeasurePotentialPlanDetail.measurePotentialPlanDetail;
        Map<Long, MeasurePotentialPlanDetail> detailMap = queryFactory.selectFrom(planDetail)
                .where(planDetail.measurePotentialPlanId.in(planIds)
                        .and(planDetail.year.eq(request.getYear())))
                .fetch().stream()
                .collect(Collectors.toMap(MeasurePotentialPlanDetail::getMeasurePotentialPlanId, d -> d, (a, b) -> a));

        Map<Long, MeasurePotentialPlan> planByMeasureId = plans.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getNodeMeasureId, p -> p, (a, b) -> {
                    log.warn("MeasurePotentialPlan 중복 nodeMeasureId={}, 첫 번째 plan id={} 유지, 중복 plan id={}",
                            a.getNodeMeasureId(), a.getId(), b.getId());
                    return a;
                }));

        return measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotentialPlan p = planByMeasureId.get(nodeMeasureId);
            MonthlyAmounts planAmounts = toPlanAmounts(p != null ? detailMap.get(p.getId()) : null);
            return buildMeasureData(measure, request.getAccountCode(), null, planAmounts, MonthlyAmounts.ZERO);
        }).toList();
    }

    private List<CostStructureMeasureData> buildAccountActFcItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory.selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(request.getAccountCode())))
                .fetch();

        if (potentials.isEmpty()) {
            return List.of();
        }

        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        QMeasurePotentialDetail potentialDetail = QMeasurePotentialDetail.measurePotentialDetail;
        Map<Long, MeasurePotentialDetail> detailMap = queryFactory.selectFrom(potentialDetail)
                .where(potentialDetail.measurePotentialId.in(potentialIds)
                        .and(potentialDetail.year.eq(request.getYear())))
                .fetch().stream()
                .collect(Collectors.toMap(MeasurePotentialDetail::getMeasurePotentialId, d -> d, (a, b) -> a));

        Map<Long, MeasurePotential> potentialByMeasureId = potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getNodeMeasureId, p -> p, (a, b) -> {
                    log.warn("MeasurePotential 중복 nodeMeasureId={}, 첫 번째 potential id={} 유지, 중복 potential id={}",
                            a.getNodeMeasureId(), a.getId(), b.getId());
                    return a;
                }));

        return measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotential pot = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts actfcAmounts = toActFcAmounts(pot != null ? detailMap.get(pot.getId()) : null);
            return buildMeasureData(measure, request.getAccountCode(), null, MonthlyAmounts.ZERO, actfcAmounts);
        }).toList();
    }

    private List<CostStructureMeasureData> buildAccountBothItems(CostStructureAccountRequest request,
            List<Long> measureIds, Map<Long, NodeMeasure> measureMap) {
        // Plan 조회 (해당 accountCode를 가진 Plan만)
        QMeasurePotentialPlan plan = QMeasurePotentialPlan.measurePotentialPlan;
        List<MeasurePotentialPlan> plans = queryFactory.selectFrom(plan)
                .where(plan.nodeMeasureId.in(measureIds)
                        .and(plan.isActive.isTrue())
                        .and(plan.measureAccountCode.eq(request.getAccountCode())))
                .fetch();
        Map<Long, MeasurePotentialPlan> planByMeasureId = plans.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getNodeMeasureId, p -> p, (a, b) -> {
                    log.warn("MeasurePotentialPlan 중복 nodeMeasureId={}, 첫 번째 plan id={} 유지, 중복 plan id={}",
                            a.getNodeMeasureId(), a.getId(), b.getId());
                    return a;
                }));

        // Potential 조회 (해당 accountCode를 가진 Potential만)
        QMeasurePotential potential = QMeasurePotential.measurePotential;
        List<MeasurePotential> potentials = queryFactory.selectFrom(potential)
                .where(potential.nodeMeasureId.in(measureIds)
                        .and(potential.isActive.isTrue())
                        .and(potential.measureAccountCode.eq(request.getAccountCode())))
                .fetch();
        Map<Long, MeasurePotential> potentialByMeasureId = potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getNodeMeasureId, p -> p, (a, b) -> {
                    log.warn("MeasurePotential 중복 nodeMeasureId={}, 첫 번째 potential id={} 유지, 중복 potential id={}",
                            a.getNodeMeasureId(), a.getId(), b.getId());
                    return a;
                }));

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

        return measureIds.stream().map(nodeMeasureId -> {
            NodeMeasure measure = measureMap.get(nodeMeasureId);
            MeasurePotentialPlan p = planByMeasureId.get(nodeMeasureId);
            MonthlyAmounts planAmounts = toPlanAmounts(p != null ? finalPlanDetailMap.get(p.getId()) : null);
            MeasurePotential pot = potentialByMeasureId.get(nodeMeasureId);
            MonthlyAmounts actfcAmounts = toActFcAmounts(pot != null ? finalPotentialDetailMap.get(pot.getId()) : null);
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
