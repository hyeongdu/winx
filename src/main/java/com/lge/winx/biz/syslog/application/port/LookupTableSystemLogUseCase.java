package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.lookuptable.LookupTableDetailCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Lookup Table 메뉴 생성/수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(CREATE/UPDATE/DELETE)과 Lookup 항목명(enum)을 받아 상세에 기록.
 * 전사 공통이라 businessId / measureId 미사용.
 */
public interface LookupTableSystemLogUseCase {

    void save(SystemLogActionTypeCode actionType, LookupTableDetailCode itemName);
}
