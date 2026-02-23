package com.lge.winx.biz.syslog.persistence.repository;

import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemLogRepository extends JpaRepository<SystemLog, Long> {
}
