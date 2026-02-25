package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeDetailKindCode;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeNodeTypeCode;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.TreeSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TreeSystemLogService implements TreeSystemLogUseCase {

    private final SaveSystemLogUseCase saveSystemLogUseCase;

    @Override
    public void save(SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName,
                    Long nodeBusinessId, Long nodeMeasureId) {
        TreeLogDetail detail = buildTreeLogDetail(kind, nodeType, nodeName);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(detail.actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.TREE.getCode())
                .logDetail(detail.logDetail)
                .logDetailEn(detail.logDetailEn)
                .regId(ContextInfoUtil.getContextMemberNoToString())
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** kind 한 번만 switch 하고 actionType / logDetail / logDetailEn 한꺼번에 채움 */
    private static TreeLogDetail buildTreeLogDetail(SysLogTreeDetailKindCode kind,
                                                    SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return switch (kind) {
            case NODE_CREATE -> new TreeLogDetail(
                    SystemLogActionTypeCode.CREATE,
                    buildTreeCreate(nodeType, nodeName, false),
                    buildTreeCreate(nodeType, nodeName, true));
            case NODE_DELETE -> new TreeLogDetail(
                    SystemLogActionTypeCode.DELETE,
                    buildTreeDelete(nodeType, nodeName, false),
                    buildTreeDelete(nodeType, nodeName, true));
            case NODE_NAME_CHANGE, NODE_MOVE, NODE_RESTORE, STAFFING -> new TreeLogDetail(
                    SystemLogActionTypeCode.UPDATE,
                    buildTreeUpdate(kind, nodeType, nodeName, false),
                    buildTreeUpdate(kind, nodeType, nodeName, true));
        };
    }

    private static String format(String prefix, String detail) {
        return prefix + ": " + detail;
    }

    private static String treeDetailWithParams(String label, String nodeTypeDisplay, String nodeName) {
        return label + "(" + nodeTypeDisplay + ", " + nodeName + ")";
    }

    private static String buildTreeCreate(SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? SysLogTreeDetailKindCode.NODE_CREATE.getDisplayNameEn() : SysLogTreeDetailKindCode.NODE_CREATE.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
    }

    private static String buildTreeDelete(SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? SysLogTreeDetailKindCode.NODE_DELETE.getDisplayNameEn() : SysLogTreeDetailKindCode.NODE_DELETE.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
    }

    private static String buildTreeUpdate(SysLogTreeDetailKindCode kind, SysLogTreeNodeTypeCode nodeType, String nodeName, boolean forEn) {
        String menuPrefix = forEn ? SystemLogMenuTypeCode.TREE.getNameEn() : SystemLogMenuTypeCode.TREE.getName();
        String kindLabel = forEn ? kind.getDisplayNameEn() : kind.getDisplayName();
        String nodeTypeDisplay = forEn ? nodeType.getDisplayNameEn() : nodeType.getDisplayName();
        return format(menuPrefix, treeDetailWithParams(kindLabel, nodeTypeDisplay, nodeName));
    }

    private record TreeLogDetail(SystemLogActionTypeCode actionType, String logDetail, String logDetailEn) {}
}
