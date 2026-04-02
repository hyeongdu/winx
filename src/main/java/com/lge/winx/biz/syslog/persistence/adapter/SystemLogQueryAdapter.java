package com.lge.winx.biz.syslog.persistence.adapter;

import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import com.lge.winx.biz.syslog.persistence.port.SystemLogQueryPort;
import com.lge.winx.biz.syslog.persistence.repository.query.SystemLogListQueryRepository;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class SystemLogQueryAdapter implements SystemLogQueryPort {

    private final SystemLogListQueryRepository systemLogListQueryRepository;

    @Override
    public Page<SystemLog> findAll(SystemLogListFilter filter, Pageable pageable, String lang) {
        return systemLogListQueryRepository.findAll(filter, pageable, lang);
    }

    @Override
    public List<SystemLog> findAllForExport(SystemLogListFilter filter) {
        return systemLogListQueryRepository.findAllForExport(filter);
    }
}
