package com.lge.winx.biz.measure.potential.persistence.adapter;

import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import com.lge.winx.biz.measure.potential.persistence.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialPlanRepository;
import com.lge.winx.shared.AppClock;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasurePotentialPlanCommandAdapter implements MeasurePotentialPlanCommandPort {

    private static final Boolean ACTIVE = true;

    private final MeasurePotentialPlanRepository measurePotentialPlanRepository;
    private final MeasurePotentialPlanDetailRepository measurePotentialPlanDetailRepository;

    @Override
    public boolean hasAnyByNodeMeasureId(Long nodeMeasureId) {
        return measurePotentialPlanRepository.existsByNodeMeasureId(nodeMeasureId);
    }

    @Override
    @Transactional
    public void insertAll(Long nodeMeasureId, List<PotentialPlanSaveCommand> list, String regId) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (PotentialPlanSaveCommand cmd : list) {
            MeasurePotentialPlan planEntity = toNewPlanEntity(nodeMeasureId, cmd, regId);
            planEntity = measurePotentialPlanRepository.save(planEntity);
            saveDetails(planEntity.getId(), cmd.getDetailList(), regId);
        }
    }

    @Override
    @Transactional
    public void deletePlanWithDetails(Long planId) {
        measurePotentialPlanDetailRepository.deleteByMeasurePotentialPlanId(planId);
        measurePotentialPlanRepository.findById(planId).ifPresent(measurePotentialPlanRepository::delete);
    }

    @Override
    @Transactional
    public void updatePlan(Long planId, PotentialPlanSaveCommand planCmd, String regId) {
        Optional<MeasurePotentialPlan> existing = measurePotentialPlanRepository.findById(planId);
        if (existing.isEmpty()) {
            return;
        }
        MeasurePotentialPlan planEntity = existing.get();
        updatePlanEntity(planEntity, planCmd, regId);
        planEntity.setIsActive(ACTIVE);
        measurePotentialPlanRepository.save(planEntity);
    }

    @Override
    @Transactional
    public void deleteDetail(Long detailId) {
        measurePotentialPlanDetailRepository.findById(detailId).ifPresent(measurePotentialPlanDetailRepository::delete);
    }

    @Override
    @Transactional
    public void updateDetail(Long detailId, PotentialPlanDetailSaveCommand cmd, String regId) {
        Optional<MeasurePotentialPlanDetail> existing = measurePotentialPlanDetailRepository.findById(detailId);
        if (existing.isEmpty()) {
            return;
        }
        updateDetailEntity(existing.get(), cmd, regId);
        measurePotentialPlanDetailRepository.save(existing.get());
    }

    @Override
    @Transactional
    public void insertDetail(Long planId, PotentialPlanDetailSaveCommand cmd, String regId) {
        MeasurePotentialPlanDetail entity = toNewDetailEntity(planId, cmd, regId);
        measurePotentialPlanDetailRepository.save(entity);
    }

    @Override
    @Transactional
    public void insertPlanWithDetails(Long nodeMeasureId, PotentialPlanSaveCommand planCmd, List<PotentialPlanDetailSaveCommand> detailList, String regId) {
        MeasurePotentialPlan planEntity = toNewPlanEntity(nodeMeasureId, planCmd, regId);
        planEntity = measurePotentialPlanRepository.save(planEntity);
        saveDetails(planEntity.getId(), detailList, regId);
    }

    private void updatePlanEntity(MeasurePotentialPlan entity, PotentialPlanSaveCommand cmd, String updId) {
        entity.setMeasureAccountCode(cmd.getAccountCode());
        entity.setMeasureAccountName(cmd.getAccountName());
        entity.setUpdId(updId);
        entity.setUpdDtm(AppClock.nowDateTime());
    }

    private MeasurePotentialPlan toNewPlanEntity(Long nodeMeasureId, PotentialPlanSaveCommand cmd, String regId) {
        MeasurePotentialPlan entity = new MeasurePotentialPlan();
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setMeasureAccountCode(cmd.getAccountCode());
        entity.setMeasureAccountName(cmd.getAccountName());
        entity.setIsActive(ACTIVE);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        return entity;
    }

    /** 신규 plan용: detail 전부 insert */
    private void saveDetails(Long measurePotentialPlanId, List<PotentialPlanDetailSaveCommand> detailList, String regId) {
        if (detailList == null || detailList.isEmpty()) {
            return;
        }
        for (PotentialPlanDetailSaveCommand cmd : detailList) {
            MeasurePotentialPlanDetail detailEntity = toNewDetailEntity(measurePotentialPlanId, cmd, regId);
            measurePotentialPlanDetailRepository.save(detailEntity);
        }
    }

    private void updateDetailEntity(MeasurePotentialPlanDetail entity, PotentialPlanDetailSaveCommand cmd, String updId) {
        entity.setYear(cmd.getYear());
        entity.setAmountJan(cmd.getAmountJan());
        entity.setAmountFeb(cmd.getAmountFeb());
        entity.setAmountMar(cmd.getAmountMar());
        entity.setAmountApr(cmd.getAmountApr());
        entity.setAmountMay(cmd.getAmountMay());
        entity.setAmountJun(cmd.getAmountJun());
        entity.setAmountJul(cmd.getAmountJul());
        entity.setAmountAug(cmd.getAmountAug());
        entity.setAmountSep(cmd.getAmountSep());
        entity.setAmountOct(cmd.getAmountOct());
        entity.setAmountNov(cmd.getAmountNov());
        entity.setAmountDec(cmd.getAmountDec());
        entity.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(cmd));
        entity.setUpdId(updId);
        entity.setUpdDtm(AppClock.nowDateTime());
    }

    private MeasurePotentialPlanDetail toNewDetailEntity(Long measurePotentialPlanId, PotentialPlanDetailSaveCommand cmd, String regId) {
        MeasurePotentialPlanDetail entity = new MeasurePotentialPlanDetail();
        entity.setMeasurePotentialPlanId(measurePotentialPlanId);
        entity.setYear(cmd.getYear());
        entity.setAmountJan(cmd.getAmountJan());
        entity.setAmountFeb(cmd.getAmountFeb());
        entity.setAmountMar(cmd.getAmountMar());
        entity.setAmountApr(cmd.getAmountApr());
        entity.setAmountMay(cmd.getAmountMay());
        entity.setAmountJun(cmd.getAmountJun());
        entity.setAmountJul(cmd.getAmountJul());
        entity.setAmountAug(cmd.getAmountAug());
        entity.setAmountSep(cmd.getAmountSep());
        entity.setAmountOct(cmd.getAmountOct());
        entity.setAmountNov(cmd.getAmountNov());
        entity.setAmountDec(cmd.getAmountDec());
        entity.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(cmd));
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        return entity;
    }
}
