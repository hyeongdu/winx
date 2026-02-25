package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Report Download 메뉴 등록/수정/삭제/엑셀다운로드 시스템 로그 저장 UseCase.
 * 상세: CREATE/UPDATE/DELETE → "즐겨찾기 " + actionType name, EXCEL_DOWNLOAD → actionType name. nodeBusinessId 필수. measureId 미사용.
 */
public interface ReportDownloadSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType);
}
