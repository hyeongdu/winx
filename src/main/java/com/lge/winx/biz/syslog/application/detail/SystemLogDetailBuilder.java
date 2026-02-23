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

    /** Tree 메뉴: 생성 / 삭제. 상세: 노드생성(노드타입, 노드이름), 노드삭제(노드타입, 노드이름) */
    public static String build(SystemLogMenuTypeCode menuType, SystemLogActionTypeCode actionType,
                               SysLogTreeNodeTypeCode nodeType, String nodeName) {
        if (menuType != SystemLogMenuTypeCode.TREE) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        if (actionType == SystemLogActionTypeCode.CREATE) {
            return buildTreeCreate(nodeType, nodeName);
        }
        if (actionType == SystemLogActionTypeCode.DELETE) {
            return buildTreeDelete(nodeType, nodeName);
        }
        throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
    }

    /** Tree 메뉴: 수정 - 노드명변경/노드이동/노드복구/staffing */
    public static String build(SystemLogMenuTypeCode menuType, SystemLogActionTypeCode actionType,
                               SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName) {
        if (menuType != SystemLogMenuTypeCode.TREE || actionType != SystemLogActionTypeCode.UPDATE) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        return buildTreeUpdate(kind, nodeType, nodeName);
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

    /**
     * 메뉴 + 레벨 파라미터 + 접미사(SysLogDetail). Process 요청 취소, My Approvals, 레벨상향/Drop 등.
     * 예: build(MY_APPROVALS, "IL1", SysLogDetail.LEVEL_UP_SUFFIX) → "My Approvals: IL1 레벨상향"
     */
    public static String build(SystemLogMenuTypeCode menuType, String level, SysLogDetail levelSuffix) {
        return format(menuType.getName(), level + levelSuffix.getDisplayName());
    }

    /**
     * 메뉴 prefix + 동적 상세 문구. 사용자명·노드명·제목 등 런타임 값이 들어갈 때만 사용.
     * 고정 문구는 SysLogDetail + build(menuType, SysLogDetail) 사용.
     */
    public static String build(SystemLogMenuTypeCode menuType, String detail) {
        return format(menuType.getName(), detail);
    }

    /**
     * 메뉴 없이 상세 문구만. "Measure 생성" 등 (메뉴 없음) 경우. 고정 문구는 SysLogDetail 사용.
     */
    public static String buildDetailOnly(SysLogDetail detail) {
        return detail.getDisplayName();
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

    // ---------- Tree ----------
    // Tree: 노드생성(노드타입, 노드이름), 노드삭제(노드타입, 노드이름), 수정 시 kind(노드타입, 노드이름)

    /** Tree 상세 공통 형식: 라벨(노드타입, 노드이름) */
    private static String treeDetailWithParams(String label, String nodeTypeDisplay, String nodeName) {
        return label + "(" + nodeTypeDisplay + ", " + nodeName + ")";
    }

    /** Tree 노드 생성. 예: "Tree: 노드생성(Module, 청소기 사업개선)" */
    public static String buildTreeCreate(SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return format(SystemLogMenuTypeCode.TREE.getName(),
                treeDetailWithParams(SysLogTreeDetailKindCode.NODE_CREATE.getDisplayName(), nodeType.getDisplayName(), nodeName));
    }

    /** Tree 노드 삭제. 예: "Tree: 노드삭제(Module, 청소기 사업개선)" */
    public static String buildTreeDelete(SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return format(SystemLogMenuTypeCode.TREE.getName(),
                treeDetailWithParams(SysLogTreeDetailKindCode.NODE_DELETE.getDisplayName(), nodeType.getDisplayName(), nodeName));
    }

    /** Tree 노드 수정. 상세: SysLogTreeDetailKindCode 사용. 예: "Tree: 노드명변경(Module, 청소기 사업개선)" */
    public static String buildTreeUpdate(SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return format(SystemLogMenuTypeCode.TREE.getName(),
                treeDetailWithParams(kind.getDisplayName(), nodeType.getDisplayName(), nodeName));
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
}
