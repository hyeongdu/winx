package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.biz.syslog.application.component.SystemLogListKeywordEnricher;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.application.port.SystemLogQueryUseCase;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.port.SystemLogQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 시스템 로그 목록 조회 Service (페이징).
 * SystemLogQueryPort로 조회 후 SystemLogListItemEnricher(dependency)로 보강.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SystemLogQueryService implements SystemLogQueryUseCase {

    private final SystemLogQueryPort systemLogQueryPort;
    private final SystemLogListItemEnricher systemLogListItemEnricher;
    private final SystemLogListKeywordEnricher systemLogListKeywordEnricher;

    @Override
    public Page<SystemLogListItemResponse> getSystemLogs(SystemLogListFilter filter, Pageable pageable, String lang) {
        systemLogListKeywordEnricher.enrich(filter);
        Page<SystemLog> page = systemLogQueryPort.findAll(filter, pageable, lang);
        List<SystemLog> content = page.getContent();
        if (content.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, page.getTotalElements());
        }
        List<SystemLogListItemResponse> responses = systemLogListItemEnricher.enrich(content, lang);
        return new PageImpl<>(responses, pageable, page.getTotalElements());
    }
}
