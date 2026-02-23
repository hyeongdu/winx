package com.lge.winx.biz.alarm.persistence.port;

import com.lge.winx.biz.alarm.persistence.dto.AlarmSaveRowCommand;
import java.util.List;

public interface AlarmCreatePort {
    void saveAll(List<AlarmSaveRowCommand> commands);
}
