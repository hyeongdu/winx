package com.lge.winx.biz.measure.shared.persistence.mapper;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureLogCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import com.lge.winx.shared.AppClock;
import org.springframework.stereotype.Component;

@Component
public class MeasureLogMapper {

    public MeasureLog toEntity(MeasureLogCreateCommand command, String regId) {
        MeasureLog log = new MeasureLog();
        log.setNodeMeasureId(command.getNodeMeasureId());
        log.setMeasureLevelCode(command.getMeasureLevelCode());
        log.setMeasureLogTargetCode(command.getMeasureLogTargetCode());
        log.setMeasureLogTypeCode(command.getMeasureLogTypeCode());
        log.setRefHistoryId(command.getRefHistoryId());
        log.setVersion(command.getVersion());
        log.setRegId(regId);
        log.setRegDtm(AppClock.nowDateTime());
        return log;
    }
}
