package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * FAQ 메뉴 등록/수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(CREATE/UPDATE/DELETE), 상세: 질문(title). businessId / measureId 미사용.
 */
public interface FaqSystemLogUseCase {

    void save(SystemLogActionTypeCode actionType, String questionTitle);
}
