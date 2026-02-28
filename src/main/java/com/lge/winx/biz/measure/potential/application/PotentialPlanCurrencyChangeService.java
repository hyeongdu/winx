package com.lge.winx.biz.measure.potential.application;

import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.port.PotentialPlanCurrencyChangeUseCase;
import com.lge.winx.biz.measure.potential.persistence.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 통화 변경 시 plan_potential(measure_potential_plan / measure_potential_plan_detail)만 환율 적용하여 업데이트.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialPlanCurrencyChangeService implements PotentialPlanCurrencyChangeUseCase {

    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialPlanCommandPort measurePotentialPlanCommandPort;
    private final PotentialDataConvertWithFx potentialDataConvertWithFx;

    /** 통화 변경 시 plan_potential detail 전건에 환율 적용 후 DB 반영 (convertList 방식) */
    @Override
    public void applyPlanCurrencyChange(Long nodeMeasureId, Long nodeBusinessId, CurrencyCode fromCurrency, CurrencyCode toCurrency) {
        if (fromCurrency == toCurrency) {
            return;
        }
        // 수정자 ID
        String regId = ContextInfoUtil.getContextMemberNoToString();
        // 해당 measure의 potential plan 목록 조회
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findByNodeMeasureId(nodeMeasureId);
        if (plans.isEmpty()) {
            return;
        }
        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
        // plan별 detail 목록 bulk 조회
        List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(planIds);
        if (details.isEmpty()) {
            return;
        }
        // detail → 금액 DTO 목록 (환율 조회·적용은 컴포넌트 내부)
        List<PotentialDetailAmounts> inputAmounts = potentialDataConvertWithFx.fromPlanDetails(details);
        List<PotentialDetailAmounts> convertedList = potentialDataConvertWithFx.convertList(
                inputAmounts, nodeBusinessId, fromCurrency.getCode(), toCurrency.getCode());

        for (PotentialDetailAmounts a : convertedList) {
            if (a.getId() == null) {
                continue;
            }
            // 변환된 금액으로 SaveCommand 생성 후 plan detail 갱신
            PotentialPlanDetailSaveCommand cmd = toPlanDetailSaveCommand(a);
            measurePotentialPlanCommandPort.updateDetail(a.getId(), cmd, regId);
        }
    }

    /** PotentialDetailAmounts → PotentialPlanDetailSaveCommand (plan detail 갱신용) */
    private static PotentialPlanDetailSaveCommand toPlanDetailSaveCommand(PotentialDetailAmounts a) {
        PotentialPlanDetailSaveCommand cmd = new PotentialPlanDetailSaveCommand();
        cmd.setPotentialPlanDetailId(a.getId());
        cmd.setYear(a.getYear());
        cmd.setAmountJan(a.getAmountJan());
        cmd.setAmountFeb(a.getAmountFeb());
        cmd.setAmountMar(a.getAmountMar());
        cmd.setAmountApr(a.getAmountApr());
        cmd.setAmountMay(a.getAmountMay());
        cmd.setAmountJun(a.getAmountJun());
        cmd.setAmountJul(a.getAmountJul());
        cmd.setAmountAug(a.getAmountAug());
        cmd.setAmountSep(a.getAmountSep());
        cmd.setAmountOct(a.getAmountOct());
        cmd.setAmountNov(a.getAmountNov());
        cmd.setAmountDec(a.getAmountDec());
        cmd.setTotalAmount(a.getTotalAmount());
        return cmd;
    }
}
