package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import com.lge.winx.biz.measure.submission.application.port.PotentialStatusQueryUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
        List<PotentialStatusItemResponse> result = new ArrayList<>();

        // 1. Plan 행 조회
        PotentialStatusItemResponse planRow = buildPlanRow(measureId);

        // 2. Act/FC 행 조회
        PotentialStatusItemResponse actFcRow = buildActFcRow(measureId);

        // 3. Previous Month 행 조회 (전월 제출 데이터)
        PotentialStatusItemResponse previousMonthRow = buildPreviousMonthRow(measureId);

        // 4. vs Plan 행 = Act/FC - Plan (계산)
        PotentialStatusItemResponse vsPlanRow = buildDiffRow("vs Plan", actFcRow, planRow);

        // 5. vs PM 행 = Act/FC - Previous Month (계산)
        PotentialStatusItemResponse vsPmRow = buildDiffRow("vs PM", actFcRow, previousMonthRow);

        result.add(planRow);
        result.add(actFcRow);
        result.add(previousMonthRow);
        result.add(vsPlanRow);
        result.add(vsPmRow);

        return result;
    }

    // ── Plan ──────────────────────────────────────────────────────────────────

    private PotentialStatusItemResponse buildPlanRow(Long measureId) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId);

        BigDecimal jan = BigDecimal.ZERO, feb = BigDecimal.ZERO, mar = BigDecimal.ZERO,
                apr = BigDecimal.ZERO, may = BigDecimal.ZERO, jun = BigDecimal.ZERO,
                jul = BigDecimal.ZERO, aug = BigDecimal.ZERO, sep = BigDecimal.ZERO,
                oct = BigDecimal.ZERO, nov = BigDecimal.ZERO, dec = BigDecimal.ZERO;

        for (MeasurePotentialPlan plan : plans) {
            List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort
                    .findByMeasurePotentialPlanId(plan.getId());
            for (MeasurePotentialPlanDetail detail : details) {
                jan = jan.add(nullSafe(detail.getAmountJan()));
                feb = feb.add(nullSafe(detail.getAmountFeb()));
                mar = mar.add(nullSafe(detail.getAmountMar()));
                apr = apr.add(nullSafe(detail.getAmountApr()));
                may = may.add(nullSafe(detail.getAmountMay()));
                jun = jun.add(nullSafe(detail.getAmountJun()));
                jul = jul.add(nullSafe(detail.getAmountJul()));
                aug = aug.add(nullSafe(detail.getAmountAug()));
                sep = sep.add(nullSafe(detail.getAmountSep()));
                oct = oct.add(nullSafe(detail.getAmountOct()));
                nov = nov.add(nullSafe(detail.getAmountNov()));
                dec = dec.add(nullSafe(detail.getAmountDec()));
            }
        }

        return toResponse("Plan", jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
    }

    // ── Act/FC ────────────────────────────────────────────────────────────────

    private PotentialStatusItemResponse buildActFcRow(Long measureId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);

        BigDecimal jan = BigDecimal.ZERO, feb = BigDecimal.ZERO, mar = BigDecimal.ZERO,
                apr = BigDecimal.ZERO, may = BigDecimal.ZERO, jun = BigDecimal.ZERO,
                jul = BigDecimal.ZERO, aug = BigDecimal.ZERO, sep = BigDecimal.ZERO,
                oct = BigDecimal.ZERO, nov = BigDecimal.ZERO, dec = BigDecimal.ZERO;

        for (MeasurePotential potential : potentials) {
            List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                    .findByMeasurePotentialId(potential.getId());
            for (MeasurePotentialDetail detail : details) {
                jan = jan.add(nullSafe(detail.getAmountJan()));
                feb = feb.add(nullSafe(detail.getAmountFeb()));
                mar = mar.add(nullSafe(detail.getAmountMar()));
                apr = apr.add(nullSafe(detail.getAmountApr()));
                may = may.add(nullSafe(detail.getAmountMay()));
                jun = jun.add(nullSafe(detail.getAmountJun()));
                jul = jul.add(nullSafe(detail.getAmountJul()));
                aug = aug.add(nullSafe(detail.getAmountAug()));
                sep = sep.add(nullSafe(detail.getAmountSep()));
                oct = oct.add(nullSafe(detail.getAmountOct()));
                nov = nov.add(nullSafe(detail.getAmountNov()));
                dec = dec.add(nullSafe(detail.getAmountDec()));
            }
        }

        return toResponse("Act/FC", jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
    }

    // ── Previous Month ────────────────────────────────────────────────────────

    private PotentialStatusItemResponse buildPreviousMonthRow(Long measureId) {
        // 현재 시점 기준 전월 계산
        LocalDateTime now = LocalDateTime.now();
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        int prevYear = currentMonth == 1 ? currentYear - 1 : currentYear;
        int prevMonth = currentMonth == 1 ? 12 : currentMonth - 1;

        Optional<MeasureSubmission> submissionOpt = measureSubmissionQueryPort
                .findByNodeMeasureIdAndYearAndMonth(measureId, prevYear, prevMonth);

        if (submissionOpt.isEmpty()) {
            return toResponse("Previous Month",
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        MeasureSubmission submission = submissionOpt.get();
        List<MeasureSubmissionPotential> submissionPotentials = measureSubmissionPotentialQueryPort
                .findByMeasureSubmissionId(submission.getId());

        BigDecimal jan = BigDecimal.ZERO, feb = BigDecimal.ZERO, mar = BigDecimal.ZERO,
                apr = BigDecimal.ZERO, may = BigDecimal.ZERO, jun = BigDecimal.ZERO,
                jul = BigDecimal.ZERO, aug = BigDecimal.ZERO, sep = BigDecimal.ZERO,
                oct = BigDecimal.ZERO, nov = BigDecimal.ZERO, dec = BigDecimal.ZERO;

        for (MeasureSubmissionPotential sp : submissionPotentials) {
            List<MeasureSubmissionPotentialDetail> details = measureSubmissionPotentialQueryPort
                    .findDetailByMeasureSubmissionPotentialId(sp.getId());
            for (MeasureSubmissionPotentialDetail detail : details) {
                jan = jan.add(nullSafe(detail.getAmountJan()));
                feb = feb.add(nullSafe(detail.getAmountFeb()));
                mar = mar.add(nullSafe(detail.getAmountMar()));
                apr = apr.add(nullSafe(detail.getAmountApr()));
                may = may.add(nullSafe(detail.getAmountMay()));
                jun = jun.add(nullSafe(detail.getAmountJun()));
                jul = jul.add(nullSafe(detail.getAmountJul()));
                aug = aug.add(nullSafe(detail.getAmountAug()));
                sep = sep.add(nullSafe(detail.getAmountSep()));
                oct = oct.add(nullSafe(detail.getAmountOct()));
                nov = nov.add(nullSafe(detail.getAmountNov()));
                dec = dec.add(nullSafe(detail.getAmountDec()));
            }
        }

        return toResponse("Previous Month", jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
    }

    // ── Calculated Rows ───────────────────────────────────────────────────────

    /**
     * minuend - subtrahend (월별 차이 계산)
     */
    private PotentialStatusItemResponse buildDiffRow(
            String category,
            PotentialStatusItemResponse minuend,
            PotentialStatusItemResponse subtrahend) {

        return toResponse(category,
                diff(minuend.getJan(), subtrahend.getJan()),
                diff(minuend.getFeb(), subtrahend.getFeb()),
                diff(minuend.getMar(), subtrahend.getMar()),
                diff(minuend.getApr(), subtrahend.getApr()),
                diff(minuend.getMay(), subtrahend.getMay()),
                diff(minuend.getJun(), subtrahend.getJun()),
                diff(minuend.getJul(), subtrahend.getJul()),
                diff(minuend.getAug(), subtrahend.getAug()),
                diff(minuend.getSep(), subtrahend.getSep()),
                diff(minuend.getOct(), subtrahend.getOct()),
                diff(minuend.getNov(), subtrahend.getNov()),
                diff(minuend.getDec(), subtrahend.getDec()));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private PotentialStatusItemResponse toResponse(
            String category,
            BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
            BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
            BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {

        BigDecimal yearTotal = jan.add(feb).add(mar).add(apr).add(may).add(jun)
                .add(jul).add(aug).add(sep).add(oct).add(nov).add(dec);

        return PotentialStatusItemResponse.builder()
                .category(category)
                .yearTotal(yearTotal)
                .jan(jan).feb(feb).mar(mar).apr(apr)
                .may(may).jun(jun).jul(jul).aug(aug)
                .sep(sep).oct(oct).nov(nov).dec(dec)
                .build();
    }

    private BigDecimal nullSafe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private BigDecimal diff(BigDecimal minuend, BigDecimal subtrahend) {
        return nullSafe(minuend).subtract(nullSafe(subtrahend));
    }
}
