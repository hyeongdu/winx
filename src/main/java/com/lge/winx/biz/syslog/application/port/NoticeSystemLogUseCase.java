package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

/**
 * Notice 메뉴 생성/수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(CREATE/UPDATE/DELETE)과 공지 제목(1개)을 받아 상세에 기록.
 * nodeBusinessId 1개 필수. measureId 미사용.
 */
public interface NoticeSystemLogUseCase {

    void save(SystemLogActionTypeCode actionType, String noticeTitle, Long nodeBusinessId);
}
