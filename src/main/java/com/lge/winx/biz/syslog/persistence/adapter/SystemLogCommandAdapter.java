package com.lge.winx.biz.syslog.persistence.adapter;

import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.port.SystemLogCommandPort;
import com.lge.winx.biz.syslog.persistence.repository.SystemLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SystemLogCommandAdapter implements SystemLogCommandPort {

    private final SystemLogRepository systemLogRepository;

    @Override
    public void save(SystemLog entity) {
        systemLogRepository.save(entity);
    }
}
