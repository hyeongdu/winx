package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusDetailResponse;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.lge.winx.common.enums.PotentialRowType;
import com.lge.winx.shared.AppClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialStatusQueryService implements PotentialStatusQueryUseCase {

        private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
        private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
        private final MeasurePotentialQueryPort measurePotentialQueryPort;
        private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
        private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
        private final MeasureSubmissionPotentialQueryPort measureSubmissionPotentialQueryPort;

        @Override
        public List<PotentialStatusItemResponse> getPotentialStatus(Long measureId) {
                // 1. Plan 행: bulk 조회 후 year별 그룹핑
                List<PotentialStatusDetailResponse> planDetails = buildPlanDetails(measureId);

                // 2. Act/FC 행: bulk 조회 후 year별 그룹핑
                ActFcResult actFcResult = buildActFcDetails(measureId);
                List<PotentialStatusDetailResponse> actFcDetails = actFcResult.details();

                // 3. Plan + ActFc 기준으로 표시해야 할 year 목록 수집 (insertion-order 유지)
                List<Integer> referenceYears = Stream.concat(
                                planDetails.stream().map(PotentialStatusDetailResponse::getYear),
                                actFcDetails.stream().map(PotentialStatusDetailResponse::getYear))
                                .distinct()
                                .toList();

                // 4. Previous Month 행: 데이터 없으면 reference year 수만큼 0으로 채움
                List<PotentialStatusDetailResponse> rawPmDetails = buildPreviousMonthDetails(measureId);
                boolean hasPmData = !rawPmDetails.isEmpty();
                List<PotentialStatusDetailResponse> pmDetails = fillWithZeros(rawPmDetails, referenceYears);

                // 5. vs Plan = Act/FC - Plan
                List<PotentialStatusDetailResponse> vsPlanDetails = diffDetails(actFcDetails, planDetails);

                // 6. vs PM = Act/FC - Previous Month (PM 실데이터 없으면 0으로 채움)
                List<PotentialStatusDetailResponse> vsPmDetails = hasPmData
                                ? diffDetails(actFcDetails, pmDetails)
                                : fillWithZeros(List.of(), referenceYears);

                return List.of(
                                toRow(PotentialRowType.PLAN, planDetails),
                                toRow(PotentialRowType.ACT_FC, actFcDetails),
                                toRow(PotentialRowType.PREVIOUS_MONTH, pmDetails),
                                toRow(PotentialRowType.VS_PLAN, vsPlanDetails),
                                toRow(PotentialRowType.VS_PM, vsPmDetails));
        }

        /**
         * details가 비어 있을 때 referenceYears 기준으로 0 채움.
         * 이미 데이터가 있으면 그대로 반환.
         */
        private List<PotentialStatusDetailResponse> fillWithZeros(
                        List<PotentialStatusDetailResponse> details,
                        List<Integer> referenceYears) {
                if (!details.isEmpty() || referenceYears.isEmpty()) {
                        return details;
                }
                return referenceYears.stream()
                                .map(this::zeroDetail)
                                .toList();
        }

        private static final String EXCLUDED_ACCOUNT_CODE = "AC0000";

        // ── Plan ──────────────────────────────────────────────────────────────────

        private List<PotentialStatusDetailResponse> buildPlanDetails(Long measureId) {
                List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId);
                if (plans.isEmpty()) {
                        return List.of();
                }

                // AC0000 제외 + AC0051(영업외이익), AC0052(기타KPIs) 제외
                List<Long> planIds = plans.stream()
                                .filter(p -> !EXCLUDED_ACCOUNT_CODE.equals(p.getMeasureAccountCode()))
                                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                                                .contains(p.getMeasureAccountCode()))
                                .map(MeasurePotentialPlan::getId)
                                .toList();
                if (planIds.isEmpty()) {
                        return List.of();
                }

                // N+1 방지: plan ID 목록으로 detail 한 번에 bulk 조회
                List<MeasurePotentialPlanDetail> allDetails = measurePotentialPlanDetailQueryPort
                                .findByMeasurePotentialPlanIdIn(planIds);

                // year별 그룹핑 후 월별 합산
                return sumByYear(allDetails.stream()
                                .<MonthlyAmounts>map(d -> new MonthlyAmounts(d.getYear(),
                                                d.getAmountJan(), d.getAmountFeb(), d.getAmountMar(), d.getAmountApr(),
                                                d.getAmountMay(), d.getAmountJun(), d.getAmountJul(), d.getAmountAug(),
                                                d.getAmountSep(), d.getAmountOct(), d.getAmountNov(), d.getAmountDec()))
                                .toList());
        }

        // ── Act/FC ────────────────────────────────────────────────────────────────

        private ActFcResult buildActFcDetails(Long measureId) {
                List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);
                if (potentials.isEmpty()) {
                        return new ActFcResult(List.of(), null);
                }

                // AC0000 제외 + AC0051(영업외이익), AC0052(기타KPIs) 제외
                List<MeasurePotential> filtered = potentials.stream()
                                .filter(p -> !EXCLUDED_ACCOUNT_CODE.equals(p.getMeasureAccountCode()))
                                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                                                .contains(p.getMeasureAccountCode()))
                                .toList();
                if (filtered.isEmpty()) {
                        return new ActFcResult(List.of(), null);
                }

                // 조회 일시를 fetchedAt으로 사용 (클라이언트 제출 시 stale 검증 기준)
                LocalDateTime fetchedAt = AppClock.nowDateTime();

                List<Long> potentialIds = filtered.stream().map(MeasurePotential::getId).toList();

                // N+1 방지: potential ID 목록으로 detail 한 번에 bulk 조회
                List<MeasurePotentialDetail> allDetails = measurePotentialDetailQueryPort
                                .findByMeasurePotentialIdIn(potentialIds);

                // year별 그룹핑 후 월별 합산
                List<PotentialStatusDetailResponse> details = sumByYear(allDetails.stream()
                                .<MonthlyAmounts>map(d -> new MonthlyAmounts(d.getYear(),
                                                d.getAmountJan(), d.getAmountFeb(), d.getAmountMar(), d.getAmountApr(),
                                                d.getAmountMay(), d.getAmountJun(), d.getAmountJul(), d.getAmountAug(),
                                                d.getAmountSep(), d.getAmountOct(), d.getAmountNov(), d.getAmountDec()))
                                .toList());

                return new ActFcResult(details, fetchedAt);
        }

        // ── Previous Month ────────────────────────────────────────────────────────

        private List<PotentialStatusDetailResponse> buildPreviousMonthDetails(Long measureId) {
                LocalDateTime now = AppClock.nowDateTime();
                int currentYear = now.getYear();
                int currentMonth = now.getMonthValue();
                int prevYear = currentMonth == 1 ? currentYear - 1 : currentYear;
                int prevMonth = currentMonth == 1 ? 12 : currentMonth - 1;

                Optional<MeasureSubmission> submissionOpt = measureSubmissionQueryPort
                                .findByNodeMeasureIdAndYearAndMonth(measureId, prevYear, prevMonth);

                if (submissionOpt.isEmpty()) {
                        return List.of();
                }

                MeasureSubmission submission = submissionOpt.get();
                List<MeasureSubmissionPotential> submissionPotentials = measureSubmissionPotentialQueryPort
                                .findByMeasureSubmissionId(submission.getId());

                List<MonthlyAmounts> amounts = new ArrayList<>();
                for (MeasureSubmissionPotential sp : submissionPotentials) {
                        List<MeasureSubmissionPotentialDetail> details = measureSubmissionPotentialQueryPort
                                        .findDetailByMeasureSubmissionPotentialId(sp.getId());
                        for (MeasureSubmissionPotentialDetail d : details) {
                                amounts.add(new MonthlyAmounts(submission.getYear(), // submission의 year를 detail year로
                                                                                     // 사용
                                                d.getAmountJan(), d.getAmountFeb(), d.getAmountMar(), d.getAmountApr(),
                                                d.getAmountMay(), d.getAmountJun(), d.getAmountJul(), d.getAmountAug(),
                                                d.getAmountSep(), d.getAmountOct(), d.getAmountNov(),
                                                d.getAmountDec()));
                        }
                }

                return sumByYear(amounts);
        }

        /**
         * minuend - subtrahend: year별로 매핑하여 차이 계산.
         * - minuend가 비어 있으면 빈 리스트 반환.
         * - subtrahend에 없는 year는 0으로 처리.
         */
        private List<PotentialStatusDetailResponse> diffDetails(
                        List<PotentialStatusDetailResponse> minuend,
                        List<PotentialStatusDetailResponse> subtrahend) {

                if (minuend.isEmpty()) {
                        return List.of();
                }

                // year → detail Map (없는 year는 0으로 처리)
                Map<Integer, PotentialStatusDetailResponse> subtrahendMap = subtrahend.stream()
                                .collect(Collectors.toMap(PotentialStatusDetailResponse::getYear, d -> d, (a, b) -> a));

                return minuend.stream()
                                .map(m -> {
                                        PotentialStatusDetailResponse s = subtrahendMap.getOrDefault(m.getYear(),
                                                        zeroDetail(m.getYear()));
                                        return toDetail(m.getYear(),
                                                        diff(m.getJan(), s.getJan()), diff(m.getFeb(), s.getFeb()),
                                                        diff(m.getMar(), s.getMar()), diff(m.getApr(), s.getApr()),
                                                        diff(m.getMay(), s.getMay()), diff(m.getJun(), s.getJun()),
                                                        diff(m.getJul(), s.getJul()), diff(m.getAug(), s.getAug()),
                                                        diff(m.getSep(), s.getSep()), diff(m.getOct(), s.getOct()),
                                                        diff(m.getNov(), s.getNov()), diff(m.getDec(), s.getDec()));
                                })
                                .toList();
        }

        // ── Helpers ───────────────────────────────────────────────────────────────

        /**
         * year별로 월간 금액을 합산하여 PotentialStatusDetailResponse 리스트 반환.
         * year=null인 항목은 단일 그룹으로 처리.
         */
        private List<PotentialStatusDetailResponse> sumByYear(List<MonthlyAmounts> amounts) {
                // insertion-order 유지를 위해 LinkedHashMap 사용
                Map<Integer, BigDecimal[]> yearMap = new LinkedHashMap<>();

                for (MonthlyAmounts a : amounts) {
                        BigDecimal[] sums = yearMap.computeIfAbsent(a.year, k -> new BigDecimal[12]);
                        sums[0] = nullSafe(sums[0]).add(nullSafe(a.jan));
                        sums[1] = nullSafe(sums[1]).add(nullSafe(a.feb));
                        sums[2] = nullSafe(sums[2]).add(nullSafe(a.mar));
                        sums[3] = nullSafe(sums[3]).add(nullSafe(a.apr));
                        sums[4] = nullSafe(sums[4]).add(nullSafe(a.may));
                        sums[5] = nullSafe(sums[5]).add(nullSafe(a.jun));
                        sums[6] = nullSafe(sums[6]).add(nullSafe(a.jul));
                        sums[7] = nullSafe(sums[7]).add(nullSafe(a.aug));
                        sums[8] = nullSafe(sums[8]).add(nullSafe(a.sep));
                        sums[9] = nullSafe(sums[9]).add(nullSafe(a.oct));
                        sums[10] = nullSafe(sums[10]).add(nullSafe(a.nov));
                        sums[11] = nullSafe(sums[11]).add(nullSafe(a.dec));
                }

                return yearMap.entrySet().stream()
                                .map(e -> {
                                        BigDecimal[] s = e.getValue();
                                        return toDetail(e.getKey(), s[0], s[1], s[2], s[3], s[4], s[5],
                                                        s[6], s[7], s[8], s[9], s[10], s[11]);
                                })
                                .toList();
        }

        private PotentialStatusDetailResponse toDetail(Integer year,
                        BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
                        BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
                        BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {

                BigDecimal yearTotal = nullSafe(jan).add(nullSafe(feb)).add(nullSafe(mar)).add(nullSafe(apr))
                                .add(nullSafe(may)).add(nullSafe(jun)).add(nullSafe(jul)).add(nullSafe(aug))
                                .add(nullSafe(sep)).add(nullSafe(oct)).add(nullSafe(nov)).add(nullSafe(dec));

                return PotentialStatusDetailResponse.builder()
                                .year(year)
                                .yearTotal(yearTotal)
                                .jan(nullSafe(jan)).feb(nullSafe(feb)).mar(nullSafe(mar)).apr(nullSafe(apr))
                                .may(nullSafe(may)).jun(nullSafe(jun)).jul(nullSafe(jul)).aug(nullSafe(aug))
                                .sep(nullSafe(sep)).oct(nullSafe(oct)).nov(nullSafe(nov)).dec(nullSafe(dec))
                                .build();
        }

        private PotentialStatusDetailResponse zeroDetail(Integer year) {
                return toDetail(year, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        private PotentialStatusItemResponse toRow(PotentialRowType type,
                        List<PotentialStatusDetailResponse> details) {
                return PotentialStatusItemResponse.builder()
                                .category(type.getValue())
                                .currency(null) // TODO: 통화 정보 연동 시 교체
                                .details(details)
                                .build();
        }

        private BigDecimal nullSafe(BigDecimal value) {
                return value != null ? value : BigDecimal.ZERO;
        }

        private BigDecimal diff(BigDecimal minuend, BigDecimal subtrahend) {
                return nullSafe(minuend).subtract(nullSafe(subtrahend));
        }

        // ── Inner records ───────────────────────────────────────────────────────────

        /** Act/FC 조회 결과: 상세 목록 + stale 검증 기준 시점 */
        private record ActFcResult(
                        List<PotentialStatusDetailResponse> details,
                        LocalDateTime fetchedAt) {
        }

        private record MonthlyAmounts(
                        Integer year,
                        BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
                        BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
                        BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        }
}
