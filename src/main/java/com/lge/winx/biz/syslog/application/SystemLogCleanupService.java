package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.port.SystemLogCleanupUseCase;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.repository.SystemLogRepository;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시스템 로그 정리 Service.
 * 오늘 기준 90일 이전 reg_dtm 로그를 삭제한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemLogCleanupService implements SystemLogCleanupUseCase {

    private final SystemLogRepository systemLogRepository;

    @Override
    @Transactional
    public void execute() {
        LocalDateTime threshold = AppClock.nowDateTime().minusDays(90);
        List<SystemLog> targets = systemLogRepository.findAll().stream()
                .filter(logEntity -> logEntity.getRegDtm() != null && logEntity.getRegDtm().isBefore(threshold))
                .toList();

        if (targets.isEmpty()) {
            log.info("[SystemLogCleanup] No system logs to delete before {}", threshold);
            return;
        }

        systemLogRepository.deleteAllInBatch(targets);
        log.info("[SystemLogCleanup] Deleted {} system logs before {}", targets.size(), threshold);
    }
}

