package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * FX Rate 메뉴 등록/수정 시스템 로그 저장 UseCase.
 * 상세: "Fx Rate" + actionType name (예: "Fx Rate 생성", "Fx Rate 수정").
 * nodeBusinessId 필수 요청이나 null 가능(null이면 전체 사업부 적용). measureId 미사용.
 */
public interface FxRateSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType);
}
