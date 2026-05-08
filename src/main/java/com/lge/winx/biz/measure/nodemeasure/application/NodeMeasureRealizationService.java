package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationAggregateRowResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationYearDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.PotentialRowType;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureRealizationService implements NodeMeasureRealizationUseCase {

    private static final String CURRENCY_KRW = "KRW";

    private final NodeMeasureRepository nodeMeasureRepository;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public RealizationSectionResponse getRealization(Long id, String lang) {
        NodeMeasure nodeMeasure = nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                nodeMeasure.getNodeBusinessId(), nodeMeasure.getId());

        List<MeasureTask> activeTasks = measureTaskQueryPort.findActiveByNodeMeasureId(id);

        List<MeasurePotentialPlanDetail> planDetails = loadPlanDetails(id);
        List<MeasurePotentialDetail> realizationDetails = loadRealizationDetails(id);

        List<Integer> allYears = resolveAllYears(planDetails, realizationDetails);

        List<RealizationYearDetailResponse> planYearDetails = new ArrayList<>();
        List<RealizationYearDetailResponse> realizationYearDetails = new ArrayList<>();
        List<RealizationYearDetailResponse> gapYearDetails = new ArrayList<>();
        List<RealizationYearDetailResponse> rateYearDetails = new ArrayList<>();

        for (Integer year : allYears) {
            MonthlyValues planValues = sumPlanByYear(planDetails, year);
            MonthlyValues realizationValues = sumRealizationByYear(realizationDetails, year);
            MonthlyValues gapValues = realizationValues.subtract(planValues);
            MonthlyValues rateValues = realizationValues.achievementRate(planValues);
            BigDecimal yearTotalRate = MonthlyValues.rate(realizationValues.total(), planValues.total());

            planYearDetails.add(toYearDetail(year, planValues));
            realizationYearDetails.add(toYearDetail(year, realizationValues));
            gapYearDetails.add(toYearDetail(year, gapValues));
            rateYearDetails.add(toRateYearDetail(year, rateValues, yearTotalRate));
        }

        RealizationSectionResponse response = new RealizationSectionResponse();
        response.setRealizationStartPoint(resolveRealizationStartPoint(activeTasks));
//        response.setCumulativeMonths(sumCumulativeMonths(activeTasks));
//        response.setCumulativeProfitEffect(formatMoney(sumAllRealization(realizationDetails)));
        response.setCurrency(nodeMeasure.getCurrencyCode());
        response.setRealizationComment(nodeMeasure.getRealizationComment());
        response.setRows(List.of(
                toRow(PotentialRowType.PLAN, planYearDetails),
                toRow(PotentialRowType.REALIZATION, realizationYearDetails),
                toRow(PotentialRowType.GAP, gapYearDetails),
                toRow(PotentialRowType.ACHIEVEMENT_RATE, rateYearDetails)
        ));
        response.setApprovalHistories(
                measureApprovalHistoryQueryUseCase
                        .getApprovalHistoryByMeasureAndLevel(id, MeasureLevelCode.IL3.getCode(), lang)
                        .stream()
                        .map(ApprovalHistoryDto::from)
                        .toList()
        );
        return response;
    }

    private List<MeasurePotentialPlanDetail> loadPlanDetails(Long measureId) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)
                .stream()
                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                        .contains(p.getMeasureAccountCode()))
                .toList();
        if (plans.isEmpty()) {
            return List.of();
        }
        List<MeasurePotentialPlanDetail> details = new ArrayList<>();
        for (MeasurePotentialPlan plan : plans) {
            List<MeasurePotentialPlanDetail> rows =
                    measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(plan.getId());
            if (rows != null && !rows.isEmpty()) {
                details.addAll(rows);
            }
        }
        return details;
    }

    private List<MeasurePotentialDetail> loadRealizationDetails(Long measureId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)
                .stream()
                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                        .contains(p.getMeasureAccountCode()))
                .toList();
        if (potentials.isEmpty()) {
            return List.of();
        }
        List<MeasurePotentialDetail> details = new ArrayList<>();
        for (MeasurePotential potential : potentials) {
            List<MeasurePotentialDetail> rows =
                    measurePotentialDetailQueryPort.findByMeasurePotentialId(potential.getId());
            if (rows != null && !rows.isEmpty()) {
                details.addAll(rows);
            }
        }
        return details;
    }

    private List<Integer> resolveAllYears(List<MeasurePotentialPlanDetail> planDetails,
                                          List<MeasurePotentialDetail> realizationDetails) {
        return Stream.concat(
                planDetails.stream().map(MeasurePotentialPlanDetail::getYear),
                realizationDetails.stream().map(MeasurePotentialDetail::getYear)
        )
        .filter(Objects::nonNull)
        .distinct()
        .sorted()
        .toList();
    }

    private String resolveRealizationStartPoint(List<MeasureTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return null;
        }
        return tasks.stream()
                .map(MeasureTask::getStartDate)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .map(date -> String.format("%d-%02d", date.getYear(), date.getMonthValue()))
                .orElse(null);
    }

    private Integer sumCumulativeMonths(List<MeasureTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return 0;
        }
        return tasks.stream()
                .mapToInt(task -> monthsInclusive(task.getStartDate(), task.getEndDate()))
                .sum();
    }

    private int monthsInclusive(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return 0;
        }
        YearMonth start = YearMonth.from(startDate);
        YearMonth end = YearMonth.from(endDate);
        return Math.toIntExact(ChronoUnit.MONTHS.between(start, end) + 1);
    }

    private BigDecimal sumAllRealization(List<MeasurePotentialDetail> details) {
        if (details == null || details.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return details.stream()
                .map(this::sumMonthlyFromPotential)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private MonthlyValues sumPlanByYear(List<MeasurePotentialPlanDetail> details, Integer year) {
        MonthlyValues values = MonthlyValues.zero();
        if (year == null || details == null || details.isEmpty()) {
            return values;
        }
        for (MeasurePotentialPlanDetail detail : details) {
            if (Objects.equals(detail.getYear(), year)) {
                values = values.add(detail.getAmountJan(), detail.getAmountFeb(), detail.getAmountMar(),
                        detail.getAmountApr(), detail.getAmountMay(), detail.getAmountJun(),
                        detail.getAmountJul(), detail.getAmountAug(), detail.getAmountSep(),
                        detail.getAmountOct(), detail.getAmountNov(), detail.getAmountDec());
            }
        }
        return values;
    }

    private MonthlyValues sumRealizationByYear(List<MeasurePotentialDetail> details, Integer year) {
        MonthlyValues values = MonthlyValues.zero();
        if (year == null || details == null || details.isEmpty()) {
            return values;
        }
        for (MeasurePotentialDetail detail : details) {
            if (Objects.equals(detail.getYear(), year)) {
                values = values.add(detail.getAmountJan(), detail.getAmountFeb(), detail.getAmountMar(),
                        detail.getAmountApr(), detail.getAmountMay(), detail.getAmountJun(),
                        detail.getAmountJul(), detail.getAmountAug(), detail.getAmountSep(),
                        detail.getAmountOct(), detail.getAmountNov(), detail.getAmountDec());
            }
        }
        return values;
    }

    private BigDecimal sumMonthlyFromPotential(MeasurePotentialDetail detail) {
        return nvl(detail.getAmountJan())
                .add(nvl(detail.getAmountFeb()))
                .add(nvl(detail.getAmountMar()))
                .add(nvl(detail.getAmountApr()))
                .add(nvl(detail.getAmountMay()))
                .add(nvl(detail.getAmountJun()))
                .add(nvl(detail.getAmountJul()))
                .add(nvl(detail.getAmountAug()))
                .add(nvl(detail.getAmountSep()))
                .add(nvl(detail.getAmountOct()))
                .add(nvl(detail.getAmountNov()))
                .add(nvl(detail.getAmountDec()));
    }

    private RealizationAggregateRowResponse toRow(PotentialRowType type, List<RealizationYearDetailResponse> details) {
        RealizationAggregateRowResponse row = new RealizationAggregateRowResponse();
        row.setType(type.getValue());
        row.setDetails(details);
        return row;
    }

    private RealizationYearDetailResponse toYearDetail(Integer year, MonthlyValues values) {
        RealizationYearDetailResponse detail = new RealizationYearDetailResponse();
        detail.setYear(year);
        detail.setYearTotal(formatMoney(values.total()));
        detail.setJan(formatMoney(values.jan));
        detail.setFeb(formatMoney(values.feb));
        detail.setMar(formatMoney(values.mar));
        detail.setApr(formatMoney(values.apr));
        detail.setMay(formatMoney(values.may));
        detail.setJun(formatMoney(values.jun));
        detail.setJul(formatMoney(values.jul));
        detail.setAug(formatMoney(values.aug));
        detail.setSep(formatMoney(values.sep));
        detail.setOct(formatMoney(values.oct));
        detail.setNov(formatMoney(values.nov));
        detail.setDec(formatMoney(values.dec));
        return detail;
    }

    private RealizationYearDetailResponse toRateYearDetail(Integer year, MonthlyValues values, BigDecimal yearTotalRate) {
        RealizationYearDetailResponse detail = new RealizationYearDetailResponse();
        detail.setYear(year);
        detail.setYearTotal(formatRate(yearTotalRate));
        detail.setJan(formatRate(values.jan));
        detail.setFeb(formatRate(values.feb));
        detail.setMar(formatRate(values.mar));
        detail.setApr(formatRate(values.apr));
        detail.setMay(formatRate(values.may));
        detail.setJun(formatRate(values.jun));
        detail.setJul(formatRate(values.jul));
        detail.setAug(formatRate(values.aug));
        detail.setSep(formatRate(values.sep));
        detail.setOct(formatRate(values.oct));
        detail.setNov(formatRate(values.nov));
        detail.setDec(formatRate(values.dec));
        return detail;
    }

    private String formatMoney(BigDecimal value) {
        BigDecimal normalized = nvl(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return normalized.toPlainString();
    }

    private String formatRate(BigDecimal ratioPercent) {
        if (ratioPercent == null) {
            return "-";
        }
        BigDecimal normalized = ratioPercent.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros();
        return normalized.toPlainString() + "%";
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static class MonthlyValues {
        private final BigDecimal jan;
        private final BigDecimal feb;
        private final BigDecimal mar;
        private final BigDecimal apr;
        private final BigDecimal may;
        private final BigDecimal jun;
        private final BigDecimal jul;
        private final BigDecimal aug;
        private final BigDecimal sep;
        private final BigDecimal oct;
        private final BigDecimal nov;
        private final BigDecimal dec;

        private MonthlyValues(BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr, BigDecimal may,
                              BigDecimal jun, BigDecimal jul, BigDecimal aug, BigDecimal sep, BigDecimal oct,
                              BigDecimal nov, BigDecimal dec) {
            this.jan = jan;
            this.feb = feb;
            this.mar = mar;
            this.apr = apr;
            this.may = may;
            this.jun = jun;
            this.jul = jul;
            this.aug = aug;
            this.sep = sep;
            this.oct = oct;
            this.nov = nov;
            this.dec = dec;
        }

        private static MonthlyValues zero() {
            return new MonthlyValues(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        private MonthlyValues add(BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr, BigDecimal may,
                                  BigDecimal jun, BigDecimal jul, BigDecimal aug, BigDecimal sep, BigDecimal oct,
                                  BigDecimal nov, BigDecimal dec) {
            return new MonthlyValues(
                    this.jan.add(nvlStatic(jan)),
                    this.feb.add(nvlStatic(feb)),
                    this.mar.add(nvlStatic(mar)),
                    this.apr.add(nvlStatic(apr)),
                    this.may.add(nvlStatic(may)),
                    this.jun.add(nvlStatic(jun)),
                    this.jul.add(nvlStatic(jul)),
                    this.aug.add(nvlStatic(aug)),
                    this.sep.add(nvlStatic(sep)),
                    this.oct.add(nvlStatic(oct)),
                    this.nov.add(nvlStatic(nov)),
                    this.dec.add(nvlStatic(dec))
            );
        }

        private MonthlyValues subtract(MonthlyValues base) {
            return new MonthlyValues(
                    this.jan.subtract(base.jan),
                    this.feb.subtract(base.feb),
                    this.mar.subtract(base.mar),
                    this.apr.subtract(base.apr),
                    this.may.subtract(base.may),
                    this.jun.subtract(base.jun),
                    this.jul.subtract(base.jul),
                    this.aug.subtract(base.aug),
                    this.sep.subtract(base.sep),
                    this.oct.subtract(base.oct),
                    this.nov.subtract(base.nov),
                    this.dec.subtract(base.dec)
            );
        }

        private MonthlyValues achievementRate(MonthlyValues plan) {
            return new MonthlyValues(
                    rate(this.jan, plan.jan),
                    rate(this.feb, plan.feb),
                    rate(this.mar, plan.mar),
                    rate(this.apr, plan.apr),
                    rate(this.may, plan.may),
                    rate(this.jun, plan.jun),
                    rate(this.jul, plan.jul),
                    rate(this.aug, plan.aug),
                    rate(this.sep, plan.sep),
                    rate(this.oct, plan.oct),
                    rate(this.nov, plan.nov),
                    rate(this.dec, plan.dec)
            );
        }

        private BigDecimal total() {
            return jan.add(feb).add(mar).add(apr).add(may).add(jun).add(jul).add(aug).add(sep).add(oct).add(nov).add(dec);
        }

        private static BigDecimal rate(BigDecimal realization, BigDecimal plan) {
            if (plan == null || plan.compareTo(BigDecimal.ZERO) == 0) {
                return null;
            }
            return nvlStatic(realization)
                    .divide(plan, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));
        }

        private static BigDecimal nvlStatic(BigDecimal value) {
            return value == null ? BigDecimal.ZERO : value;
        }
    }
}
