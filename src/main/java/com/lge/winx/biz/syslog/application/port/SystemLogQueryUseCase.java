package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 시스템 로그 목록 조회 UseCase (페이징).
 * 필터 적용, reg_dtm 기준 정렬. lang에 따라 log_detail/log_detail_en 및 메뉴·액션 name/name_en 반영.
 */
public interface SystemLogQueryUseCase {

    Page<SystemLogListItemResponse> getSystemLogs(SystemLogListFilter filter, Pageable pageable, String lang);
}
