package com.lge.winx.biz.syslog.application.detail;

import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

/**
 * log_detail 문구 조합. 메뉴·액션에 따라 상세 문구를 한 곳에서 관리한다.
 * Tree / 사업 카드 전용 상세는 각 서비스(TreeSystemLogService, BusinessCardCreateSystemLogService, BusinessCardUpdateSystemLogService)에서 관리.
 */
public final class SystemLogDetailBuilder {

    private SystemLogDetailBuilder() {
    }

    private static String format(String prefix, String detail) {
        return prefix + ": " + detail;
    }

    // ---------- 진입점: 메뉴 타입 + 액션 타입에 따라 분기 ----------

    /** System 메뉴: 로그인/로그아웃 */
    public static String build(SystemLogMenuTypeCode menuType, SystemLogActionTypeCode actionType) {
        if (menuType != SystemLogMenuTypeCode.SYSTEM) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        if (actionType == SystemLogActionTypeCode.LOGIN) {
            return buildSystemLogin();
        }
        if (actionType == SystemLogActionTypeCode.LOGOUT) {
            return buildSystemLogout();
        }
        throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
    }

    /**
     * 메뉴 + 고정 상세 문구(SysLogDetail). 모든 고정 문구는 SysLogDetail 한 곳에서만 관리.
     * 예: build(AUTHORITY_TRANSFER, SysLogDetail.AUTHORITY_TRANSFER_REQUEST)
     */
    public static String build(SystemLogMenuTypeCode menuType, SysLogDetail detail) {
        return format(menuType.getName(), detail.getDisplayName());
    }

    /** 위와 동일, 영문(log_detail_en)용 */
    public static String buildEn(SystemLogMenuTypeCode menuType, SysLogDetail detail) {
        return format(menuType.getNameEn(), detail.getDisplayNameEn());
    }

    /**
     * 메뉴 + 레벨 파라미터 + 접미사(SysLogDetail). Process 요청 취소, My Approvals, 레벨상향/Drop 등.
     * 예: build(MY_APPROVALS, "IL1", SysLogDetail.LEVEL_UP_SUFFIX) → "My Approvals: IL1 레벨상향"
     */
    public static String build(SystemLogMenuTypeCode menuType, String level, SysLogDetail levelSuffix) {
        return format(menuType.getName(), level + levelSuffix.getDisplayName());
    }

    /** 위와 동일, 영문(log_detail_en)용 */
    public static String buildEn(SystemLogMenuTypeCode menuType, String level, SysLogDetail levelSuffix) {
        return format(menuType.getNameEn(), level + levelSuffix.getDisplayNameEn());
    }

    /**
     * 메뉴 prefix + 동적 상세 문구. 사용자명·노드명·제목 등 런타임 값이 들어갈 때만 사용.
     * 고정 문구는 SysLogDetail + build(menuType, SysLogDetail) 사용.
     */
    public static String build(SystemLogMenuTypeCode menuType, String detail) {
        return format(menuType.getName(), detail);
    }

    /** 위와 동일, 영문(log_detail_en)용. 동적 문구는 호출 측에서 영문 문자열을 넘긴다. */
    public static String buildEn(SystemLogMenuTypeCode menuType, String detailEn) {
        return format(menuType.getNameEn(), detailEn);
    }

    /**
     * 메뉴 없이 상세 문구만. "Measure 생성" 등 (메뉴 없음) 경우. 고정 문구는 SysLogDetail 사용.
     */
    public static String buildDetailOnly(SysLogDetail detail) {
        return detail.getDisplayName();
    }

    /** 위와 동일, 영문(log_detail_en)용 */
    public static String buildDetailOnlyEn(SysLogDetail detail) {
        return detail.getDisplayNameEn();
    }

    /** 동적 상세만 (고정이 아닐 때) */
    public static String buildDetailOnly(String detail) {
        return detail;
    }

    /**
     * 임의 prefix + 상세 문구. 메뉴 enum이 없거나 커스텀 prefix가 필요할 때.
     * 예: "사업 카드: 사업명수정" (BUSINESS_CARD 사용 시 build(menuType, detail)로 대체 가능)
     */
    public static String buildWithPrefix(String prefix, String detail) {
        return format(prefix, detail);
    }

    /** 위와 동일, 영문(log_detail_en)용. prefixEn, detailEn는 호출 측에서 넘긴다. */
    public static String buildWithPrefixEn(String prefixEn, String detailEn) {
        return format(prefixEn, detailEn);
    }

    // ---------- System ----------

    /** System 로그인. 예: "System: 로그인" */
    public static String buildSystemLogin() {
        return format("System", SystemLogActionTypeCode.LOGIN.getName());
    }

    /** System 로그아웃. 예: "System: 로그아웃" */
    public static String buildSystemLogout() {
        return format("System", SystemLogActionTypeCode.LOGOUT.getName());
    }

    /** System 로그인 영문 (log_detail_en). 저장 시 한국어·영문 둘 다 넣을 때 사용 */
    public static String buildSystemLoginEn() {
        return format("System", "Login");
    }

    /** System 로그아웃 영문 (log_detail_en). 저장 시 한국어·영문 둘 다 넣을 때 사용 */
    public static String buildSystemLogoutEn() {
        return format("System", "Logout");
    }
}
