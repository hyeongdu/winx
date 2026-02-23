package com.lge.winx.biz.syslog.application.detail;

import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeDetailKindCode;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeNodeTypeCode;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

/**
 * log_detail 문구 조합. 메뉴·액션에 따라 상세 문구를 한 곳에서 관리한다.
 */
public final class SystemLogDetailBuilder {

    private SystemLogDetailBuilder() {
    }

    private static String format(String prefix, String detail) {
        return prefix + ": " + detail;
    }



    // ---------- 진입점: 메뉴 타입 + 액션 타입에 따라 분기 ----------

    /** Tree 메뉴: 생성/삭제. forEn true면 log_detail_en용 */
    public static String build(SystemLogMenuTypeCode menuType, SystemLogActionTypeCode actionType,
                               SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        if (menuType != SystemLogMenuTypeCode.TREE) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        if (actionType == SystemLogActionTypeCode.CREATE) {
            return buildTreeCreate(nodeType, nodeName, forEn);
        }
        if (actionType == SystemLogActionTypeCode.DELETE) {
            return buildTreeDelete(nodeType, nodeName, forEn);
        }
        throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
    }

    /** Tree 메뉴: 수정. forEn true면 log_detail_en용 */
    public static String build(SystemLogMenuTypeCode menuType, SystemLogActionTypeCode actionType,
                               SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        if (menuType != SystemLogMenuTypeCode.TREE || actionType != SystemLogActionTypeCode.UPDATE) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        return buildTreeUpdate(kind, nodeType, nodeName, forEn);
    }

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

    // ---------- Tree ----------
    // Tree: 노드생성(노드타입, 노드이름), 노드삭제(노드타입, 노드이름), 수정 시 kind(노드타입, 노드이름)

    /** Tree 상세 공통 형식: 라벨(노드타입, 노드이름). 한/영 동일 포맷이라 하나로 통일 */
    private static String treeDetailWithParams(String label, String nodeTypeDisplay, String nodeName) {
        return label + "(" + nodeTypeDisplay + ", " + nodeName + ")";
    }

    /** Tree 노드 생성. forEn true면 영문(메뉴·라벨·노드타입 모두 getXxxEn() 사용) */
    private static String buildTreeCreate(SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? SysLogTreeDetailKindCode.NODE_CREATE.getDisplayNameEn() : SysLogTreeDetailKindCode.NODE_CREATE.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
    }

    /** Tree 노드 삭제. forEn true면 영문 */
    private static String buildTreeDelete(SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? SysLogTreeDetailKindCode.NODE_DELETE.getDisplayNameEn() : SysLogTreeDetailKindCode.NODE_DELETE.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
    }

    /** Tree 노드 수정. forEn true면 영문 */
    private static String buildTreeUpdate(SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? kind.getDisplayNameEn() : kind.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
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
