package com.lge.winx.iam.application.port;

import com.lge.winx.iam.application.dto.UserAuthoritySaveCommand;

public interface UserAuthorityCommandUseCase {

    /**
     * IAM 연동용 사용자 권한 이력을 USER_AUTHORITY 테이블에 신규 적재한다.
     * 이 use case는 현재 시스템 권한 상태를 수정하는 목적이 아니라,
     * 권한 생성/수정/삭제 시점의 변경 이력을 IAM 전달용 데이터로 남기기 위한 용도로 사용한다.
     *
     * @param command USER_AUTHORITY 적재에 필요한 사용자 코드, 사번, 권한 코드, 사용 여부, 비고 정보
     */
    void save(UserAuthoritySaveCommand command);
}
