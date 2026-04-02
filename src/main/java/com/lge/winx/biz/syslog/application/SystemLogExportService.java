package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.biz.syslog.application.component.SystemLogListKeywordEnricher;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.application.port.SystemLogExportUseCase;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.port.SystemLogQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시스템 로그 내보내기 Service (페이지네이션 없음).
 * SystemLogQueryPort로 전체 조회 후 SystemLogListItemEnricher(dependency)로 보강.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SystemLogExportService implements SystemLogExportUseCase {

    private final SystemLogQueryPort systemLogQueryPort;
    private final SystemLogListItemEnricher systemLogListItemEnricher;
    private final SystemLogListKeywordEnricher systemLogListKeywordEnricher;

    @Override
    public List<SystemLogListItemResponse> getSystemLogsForExport(SystemLogListFilter filter, String lang) {
        systemLogListKeywordEnricher.enrich(filter);
        List<SystemLog> content = systemLogQueryPort.findAllForExport(filter);
        return systemLogListItemEnricher.enrich(content, lang);
    }
}
