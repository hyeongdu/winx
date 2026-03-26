package com.lge.winx.biz.measure.potential.application;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.measurelog.application.component.MeasurePotentialHistoryVersionResolver;
import com.lge.winx.biz.measure.potential.application.port.PotentialImplementationDataFromPlanUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 01→02 PLAN 승인 완료 시 potential plan → potential → potential_history (version 0),
 * plan_detail → potential_detail → potential_detail_history (version 0). measure edit 등에서 재사용.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialImplementationDataFromPlanService implements PotentialImplementationDataFromPlanUseCase {

    private final MeasurePotentialHistoryVersionResolver measurePotentialHistoryVersionResolver;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialCommandPort measurePotentialCommandPort;
    private final MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;
    private final MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
    private final MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;

    @Override
    public void copyFromPlan(Long nodeMeasureId) {
        String regId = ContextInfoUtil.getContextUser().id();
        LocalDateTime now = AppClock.nowDateTime();
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        int planCopyVersion = measurePotentialHistoryVersionResolver.nextVersionForMeasure(nodeMeasureId);

        for (MeasurePotentialPlan plan : plans) {
            // 1. plan → potential 저장
            MeasurePotential potential = toPotential(plan, regId, now);
            potential = measurePotentialCommandPort.save(potential);

            // 2. potential → potential_history (version 0) 저장
            MeasurePotentialHistory history = toPotentialHistory(potential, regId, now, planCopyVersion);
            MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

            // 3. plan_detail → detail → detail_history (version 0) 저장 (해당 potential 기준)
            List<MeasurePotentialPlanDetail> planDetails = measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(plan.getId());
            for (MeasurePotentialPlanDetail planDetail : planDetails) {
                MeasurePotentialDetail detail = toPotentialDetail(planDetail, potential.getId(), regId, now);
                detail = measurePotentialDetailCommandPort.save(detail);

                MeasurePotentialDetailHistory detailHistory =
                        toPotentialDetailHistory(detail, savedHistory.getId(), regId, now);
                measurePotentialDetailHistoryCommandPort.save(detailHistory);
            }
        }
    }

    private static MeasurePotential toPotential(MeasurePotentialPlan plan, String regId, LocalDateTime now) {
        MeasurePotential p = new MeasurePotential();
        p.setNodeMeasureId(plan.getNodeMeasureId());
        p.setMeasureAccountCode(plan.getMeasureAccountCode());
        p.setMeasureAccountName(plan.getMeasureAccountName());
        p.setTrackingId(plan.getTrackingId());
        p.setIsActive(plan.getIsActive());
        p.setRegId(regId);
        p.setRegDtm(now);
        p.setUpdId(regId);
        p.setUpdDtm(now);
        return p;
    }

    private static MeasurePotentialHistory toPotentialHistory(
            MeasurePotential potential, String regId, LocalDateTime now, int version) {
        MeasurePotentialHistory h = new MeasurePotentialHistory();
        h.setMeasurePotentialId(potential.getId());
        h.setNodeMeasureId(potential.getNodeMeasureId());
        h.setMeasureAccountCode(potential.getMeasureAccountCode());
        h.setMeasureAccountName(potential.getMeasureAccountName());
        h.setVersion(version);
        h.setIsChanged(Boolean.FALSE);
        h.setIsChangedMeasureAccountCode(Boolean.FALSE);
        h.setIsChangedMeasureAccountName(Boolean.FALSE);
        // TODO: remove legacy potential_change_type_code dependent flow completely.
        // h.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode());
        h.setRegId(regId);
        h.setRegDtm(now);
        return h;
    }

    private static MeasurePotentialDetail toPotentialDetail(MeasurePotentialPlanDetail planDetail, Long measurePotentialId, String regId, LocalDateTime now) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setMeasurePotentialId(measurePotentialId);
        d.setYear(planDetail.getYear());
        d.setAmountJan(planDetail.getAmountJan());
        d.setAmountFeb(planDetail.getAmountFeb());
        d.setAmountMar(planDetail.getAmountMar());
        d.setAmountApr(planDetail.getAmountApr());
        d.setAmountMay(planDetail.getAmountMay());
        d.setAmountJun(planDetail.getAmountJun());
        d.setAmountJul(planDetail.getAmountJul());
        d.setAmountAug(planDetail.getAmountAug());
        d.setAmountSep(planDetail.getAmountSep());
        d.setAmountOct(planDetail.getAmountOct());
        d.setAmountNov(planDetail.getAmountNov());
        d.setAmountDec(planDetail.getAmountDec());
        d.setTotalAmount(planDetail.getTotalAmount());
        d.setRegId(regId);
        d.setRegDtm(now);
        d.setUpdId(regId);
        d.setUpdDtm(now);
        return d;
    }

    private static MeasurePotentialDetailHistory toPotentialDetailHistory(
            MeasurePotentialDetail detail,
            Long measurePotentialHistoryId,
            String regId,
            LocalDateTime now) {
        MeasurePotentialDetailHistory h = new MeasurePotentialDetailHistory();
        h.setMeasurePotentialDetailId(detail.getId());
        h.setMeasurePotentialHistoryId(measurePotentialHistoryId);
        h.setYear(detail.getYear());
        // TODO: remove legacy detail_history.version dependent flow completely.
        h.setAmountJan(detail.getAmountJan());
        h.setAmountFeb(detail.getAmountFeb());
        h.setAmountMar(detail.getAmountMar());
        h.setAmountApr(detail.getAmountApr());
        h.setAmountMay(detail.getAmountMay());
        h.setAmountJun(detail.getAmountJun());
        h.setAmountJul(detail.getAmountJul());
        h.setAmountAug(detail.getAmountAug());
        h.setAmountSep(detail.getAmountSep());
        h.setAmountOct(detail.getAmountOct());
        h.setAmountNov(detail.getAmountNov());
        h.setAmountDec(detail.getAmountDec());
        h.setTotalAmount(detail.getTotalAmount());
        h.setIsChangedJan(Boolean.FALSE);
        h.setIsChangedFeb(Boolean.FALSE);
        h.setIsChangedMar(Boolean.FALSE);
        h.setIsChangedApr(Boolean.FALSE);
        h.setIsChangedMay(Boolean.FALSE);
        h.setIsChangedJun(Boolean.FALSE);
        h.setIsChangedJul(Boolean.FALSE);
        h.setIsChangedAug(Boolean.FALSE);
        h.setIsChangedSep(Boolean.FALSE);
        h.setIsChangedOct(Boolean.FALSE);
        h.setIsChangedNov(Boolean.FALSE);
        h.setIsChangedDec(Boolean.FALSE);
        h.setIsChangedTotalAmount(Boolean.FALSE);
        h.setRegId(regId);
        h.setRegDtm(now);
        return h;
    }
}
