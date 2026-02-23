package com.lge.winx.biz.syslog.persistence.port;

import com.lge.winx.biz.syslog.persistence.entity.SystemLog;

/**
 * 시스템 로그 저장 Port.
 */
public interface SystemLogCommandPort {

    void save(SystemLog entity);
}
