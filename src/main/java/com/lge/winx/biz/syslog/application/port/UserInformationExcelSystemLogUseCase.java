package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * User Information 메뉴 엑셀 다운로드/업로드 시스템 로그 저장 UseCase.
 * SystemLogActionTypeCode.EXCEL_DOWNLOAD / EXCEL_UPLOAD 사용. measure 미관련으로 nodeMeasureId 미사용.
 */
public interface UserInformationExcelSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType);
}
