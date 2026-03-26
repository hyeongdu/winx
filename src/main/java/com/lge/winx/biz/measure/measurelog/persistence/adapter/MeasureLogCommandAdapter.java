package com.lge.winx.biz.measure.measurelog.persistence.adapter;

import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureLogJpaRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureLogCommandAdapter implements MeasureLogCommandPort {

    private final MeasureLogJpaRepository measureLogJpaRepository;

    @Override
    public void save(Long nodeMeasureId, String measureLevelCode, String measureLogTargetCode,
            String measureLogTypeCode, Long refHistoryId, Integer version) {
        MeasureLog entity = new MeasureLog();
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setMeasureLevelCode(measureLevelCode);
        entity.setMeasureLogTargetCode(measureLogTargetCode);
        entity.setMeasureLogTypeCode(measureLogTypeCode);
        entity.setRefHistoryId(refHistoryId);
        entity.setVersion(version);
        entity.setRegId(ContextInfoUtil.getContextUser().id());
        entity.setRegDtm(AppClock.nowDateTime());
        measureLogJpaRepository.save(entity);
    }
}
