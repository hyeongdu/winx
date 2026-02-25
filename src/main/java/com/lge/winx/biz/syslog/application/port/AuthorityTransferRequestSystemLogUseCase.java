package com.lge.winx.biz.syslog.application.port;

/**
 * 권한 이관 신청 메뉴 요청 시스템 로그 저장 UseCase.
 * 액션: 요청, 상세: 권한 이관 (ApprovalRequestTypeCode.AUTHORITY_CHANGE).
 */
public interface AuthorityTransferRequestSystemLogUseCase {

    void save(Long nodeBusinessId, Long nodeMeasureId);
}
