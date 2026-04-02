package com.lge.winx.biz.syslog.persistence.port;

import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 시스템 로그 조회 Port.
 * 필터(nodeBusinessId 필수, 나머지 선택) 적용 후 reg_dtm 기준 정렬.
 */
public interface SystemLogQueryPort {

    Page<SystemLog> findAll(SystemLogListFilter filter, Pageable pageable, String lang);

    /** 페이징 없이 전체 목록 조회 (엑셀 다운로드용). */
    List<SystemLog> findAllForExport(SystemLogListFilter filter);
}
