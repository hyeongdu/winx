package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Target Upload 메뉴 등록/수정/엑셀다운로드 시스템 로그 저장 UseCase.
 * 상세: actionType name만 (예: 생성, 수정, 엑셀다운로드). nodeBusinessId 필수. measureId 미사용.
 */
public interface TargetUploadSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType);
}
