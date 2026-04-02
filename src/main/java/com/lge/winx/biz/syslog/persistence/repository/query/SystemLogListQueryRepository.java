package com.lge.winx.biz.syslog.persistence.repository.query;

import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SystemLogListQueryRepository {

    Page<SystemLog> findAll(SystemLogListFilter filter, Pageable pageable, String lang);

    /** 페이징 없이 필터 조건에 맞는 전체 목록 조회 (엑셀 다운로드용). reg_dtm desc 정렬. */
    List<SystemLog> findAllForExport(SystemLogListFilter filter);
}
