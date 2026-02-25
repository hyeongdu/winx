package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.businesscard.SysLogBusinessCardDetailCode;

import java.util.List;

/**
 * 사업 카드 수정 시스템 로그 저장 UseCase.
 * 여러 항목 수정 시 "사업 카드: 표시상태, 사업이름, 배경 이미지" 형태로 한 건 저장.
 */
public interface BusinessCardUpdateSystemLogUseCase {

    void save(List<SysLogBusinessCardDetailCode> details, Long nodeBusinessId, String nodeBusinessName);
}
