package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.setting.SettingDetailCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Setting 메뉴 수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(UPDATE/DELETE)과 변경·삭제된 설정값(enum)을 받아 상세에 기록.
 * measure 미관련으로 nodeMeasureId 미사용.
 */
public interface SettingSystemLogUseCase {

    void save(Long nodeBusinessId, SystemLogActionTypeCode actionType, SettingDetailCode settingValue);
}
