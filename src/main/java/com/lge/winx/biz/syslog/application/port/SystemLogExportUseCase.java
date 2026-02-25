package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import java.util.List;

/**
 * 시스템 로그 내보내기 UseCase (페이지네이션 없음).
 * 동일 필터로 전체 조회 후 목록 반환. 프론트에서 JSON 수신 후 엑셀 등 가공.
 */
public interface SystemLogExportUseCase {

    List<SystemLogListItemResponse> getSystemLogsForExport(SystemLogListFilter filter, String lang);
}
