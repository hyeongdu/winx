package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.common.enums.SystemLogActionTypeCode;

import java.util.List;

/**
 * Notice 메뉴 생성/수정/삭제 시스템 로그 저장 UseCase.
 * 액션 타입(CREATE/UPDATE/DELETE)과 공지 제목(한/영)을 받아 상세에 기록.
 * nodeBusinessIds가 null이면 1건(노드 null), 리스트면 비즈니스별로 그 수만큼 로그 저장. measureId 미사용.
 */
public interface NoticeSystemLogUseCase {

    void save(SystemLogActionTypeCode actionType, String noticeTitleKo, String noticeTitleEn, List<Long> nodeBusinessIds);
}
