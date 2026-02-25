package com.lge.winx.biz.syslog.application.port;

/**
 * 기본 정보 변경(Profile) 메뉴 수정 시스템 로그 저장 UseCase.
 * 액션: 수정, 상세: "프로필". businessId / measureId 미사용.
 */
public interface ProfileSystemLogUseCase {

    void save();
}
