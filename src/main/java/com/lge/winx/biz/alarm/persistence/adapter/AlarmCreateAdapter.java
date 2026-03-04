package com.lge.winx.biz.alarm.persistence.adapter;

import com.lge.winx.biz.alarm.persistence.dto.AlarmSaveRowCommand;
import com.lge.winx.biz.alarm.persistence.entity.Alarm;
import com.lge.winx.biz.alarm.persistence.port.AlarmCreatePort;
import com.lge.winx.biz.alarm.persistence.repository.AlarmJpaRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AlarmCreateAdapter implements AlarmCreatePort {

    private final AlarmJpaRepository alarmJpaRepository;

    @Override
    public void saveAll(List<AlarmSaveRowCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            return;
        }

        List<Alarm> alarms = new ArrayList<>(commands.size());
        for (AlarmSaveRowCommand command : commands) {
            Alarm alarm = new Alarm();
            alarm.setNodeBusinessId(command.getNodeBusinessId());
            alarm.setNodeMeasureId(command.getNodeMeasureId());
            alarm.setAlarmActionCode(command.getAlarmActionCode());
            alarm.setReceiverId(command.getReceiverId());
            alarm.setTitle(command.getTitle());
            alarm.setTitleEn(command.getTitleEn());
            alarm.setMessage(command.getMessage());
            alarm.setMessageEn(command.getMessageEn());
            alarm.setIsRead(command.getIsRead());
            alarm.setReadDtm(command.getReadDtm());
            alarm.setRegDtm(command.getRegDtm());
            alarm.setRegId(command.getRegId());
            alarms.add(alarm);
        }

        alarmJpaRepository.saveAll(alarms);
    }
}
