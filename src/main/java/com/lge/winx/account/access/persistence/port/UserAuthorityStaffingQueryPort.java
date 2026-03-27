package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;

import java.util.List;

public interface UserAuthorityStaffingQueryPort {

    /**
     * 특정 role 기준 후보자 조회 (CandidateType에 따라 role code 또는 role level 사용)
     */
    List<UserStaffingCandidateDto> findEligibleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    );

    /**
     * 특정 사용자가 해당 role에 staffing 가능한지 검증
     * 
     * staffing 가능 여부 판단 기준
     * - user.id -> user.user_code
     * - USER_AUTHORITY.user_code + responsibility_option_code(사업코드)
     * - USER_AUTHORITY.use_flag = 'Y'
     * - USER_AUTHORITY.responsibility_code -> AUTHORITY.responsibility_code
     * - AUTHORITY.use_flag = 'Y'
     * - AUTHORITY.role_code -> role.code
     * - role.level >= minRoleLevel
     *
     * 조회 결과가 없으면 아래 순서로 데이터 확인
     * 1. user.id / user_code / is_active
     * 2. node_business.id / code / is_active
     * 3. USER_AUTHORITY.user_code / responsibility_option_code / responsibility_code / use_flag
     * 4. AUTHORITY.responsibility_code / role_code / use_flag
     * 5. role.code / level / is_active
     */
    boolean existsEligibleUser(
            Long userId,
            Long businessId,
            CandidateType candidateType
    );

    /**
     * 특정 role에 해당하는 사람만 정확히 조회 (board coach 등)
     */
    List<UserStaffingCandidateDto> findExactRoleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    );
}