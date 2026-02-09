package com.lge.winx.biz.measure.nodemeasure.application.port;

public interface MeasureStaffingUseCase {


    /*
    <내부 처리/검증해야할 사항>
        `1. measureId 존재/활성 여부 확인
        2. measure의 businessId == 요청 businessId 검증
        3. pmo/moduleLeader/moduleController/boardCoach 4명 모두 필수 + 중복 금지
        4. measureOwner 필수(단, 4명과 중복은 허용)
        5. upd_id, upd_dtm 갱신 (upd_id는 로그인 사용자 ID)
        6. 권한: Admin/PMO만 허용`
*/
    void updateStaffing(Long measureId, Long businessId, Long pmoId, Long moduleLeaderId,
                               Long moduleControllerId, Long boardCoachId, Long measureOwnerId);
}
