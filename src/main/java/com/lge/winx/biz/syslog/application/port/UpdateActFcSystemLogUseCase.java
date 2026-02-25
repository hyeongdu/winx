package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.updateactfc.UpdateActFcDetailCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Update(Act/Fc) 시스템 로그 저장 UseCase.
 * 액션타입(생성/수정/삭제)에 따라 한 건 저장.
 */
public interface UpdateActFcSystemLogUseCase {

    void save(SystemLogActionTypeCode actionType, UpdateActFcDetailCode detail,
              Long nodeBusinessId, Long nodeMeasureId);
}
