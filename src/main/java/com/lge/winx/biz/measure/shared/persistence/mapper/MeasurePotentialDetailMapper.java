package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MeasurePotentialDetailMapper {

    public MeasurePotential toEntity(
            Long nodeMeasureId,
            SavePotentialExecutionItemRequest item,
            String userId,
            LocalDateTime now,
            int trackingId) {

        MeasurePotential potential = new MeasurePotential();
        potential.setNodeMeasureId(nodeMeasureId);
        potential.setMeasureAccountCode(item.getMeasureAccountCode());
        potential.setMeasureAccountName(item.getMeasureAccountName() != null ? item.getMeasureAccountName() : "");
        potential.setTrackingId(trackingId);
        potential.setIsActive(true);
        potential.setRegId(userId);
        potential.setRegDtm(now);
        potential.setUpdId(userId);
        potential.setUpdDtm(now);

        return potential;
    }

    public MeasurePotentialDetail toEntity(
            Long measurePotentialId,
            SavePotentialExecutionItemRequest item,
            String userId,
            LocalDateTime now) {

        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setMeasurePotentialId(measurePotentialId);
        detail.setYear(item.getYear());
        detail.setAmountJan(item.getAmountJan());
        detail.setAmountFeb(item.getAmountFeb());
        detail.setAmountMar(item.getAmountMar());
        detail.setAmountApr(item.getAmountApr());
        detail.setAmountMay(item.getAmountMay());
        detail.setAmountJun(item.getAmountJun());
        detail.setAmountJul(item.getAmountJul());
        detail.setAmountAug(item.getAmountAug());
        detail.setAmountSep(item.getAmountSep());
        detail.setAmountOct(item.getAmountOct());
        detail.setAmountNov(item.getAmountNov());
        detail.setAmountDec(item.getAmountDec());
        detail.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(item));
        detail.setRegId(userId);
        detail.setRegDtm(now);
        detail.setUpdId(userId);
        detail.setUpdDtm(now);

        return detail;
    }
}
