package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * User Information 메뉴 생성/수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(CREATE/UPDATE/DELETE)과 사용자 이름(1개, 한글 아님)·직책(한/영)을 받아 서비스에서 상세 문구 조합.
 * measure 미관련으로 nodeMeasureId 미사용.
 */
public interface UserInformationCrudSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType, String userName, String positionKo, String positionEn);
}
