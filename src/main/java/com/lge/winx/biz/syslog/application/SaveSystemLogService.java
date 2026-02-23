package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.port.SystemLogCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SaveSystemLogService implements SaveSystemLogUseCase {

    private final SystemLogCommandPort systemLogCommandPort;

    @Override
    public void save(SystemLogSaveCommand command) {
        SystemLog entity = new SystemLog();
        String ip = command.getIp() != null && !command.getIp().isBlank()
                ? command.getIp()
                : ContextInfoUtil.getClientIp();
        entity.setIp(ip);
        entity.setNodeMeasureId(command.getNodeMeasureId());
        entity.setNodeBusinessId(command.getNodeBusinessId());
        entity.setSystemLogActionTypeCode(command.getSystemLogActionTypeCode());
        entity.setSystemLogMenuTypeCode(command.getSystemLogMenuTypeCode());
        entity.setLogDetail(command.getLogDetail());
        entity.setLogDetailEn(command.getLogDetailEn());
        entity.setRegDtm(AppClock.nowDateTime());
        entity.setRegId(command.getRegId() != null ? command.getRegId() : "SYSTEM");
        systemLogCommandPort.save(entity);
    }
}
