package com.lge.winx.biz.syslog.application;

import com.lge.winx.biz.syslog.application.detail.SystemLogDetailBuilder;
import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeDetailKindCode;
import com.lge.winx.biz.syslog.application.enums.tree.SysLogTreeNodeTypeCode;
import com.lge.winx.biz.syslog.application.port.SaveSystemLogUseCase;
import com.lge.winx.biz.syslog.application.port.TreeSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.common.enums.SystemLogMenuTypeCode;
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
                    String regId, Long nodeBusinessId, Long nodeMeasureId) {
        TreeLogDetail detail = buildTreeLogDetail(kind, nodeType, nodeName);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(detail.actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.TREE.getCode())
                .logDetail(detail.logDetail)
                .logDetailEn(detail.logDetailEn)
                .regId(regId)
                .build();
        saveSystemLogUseCase.save(command);
    }

    /** kind 한 번만 switch 하고 actionType / logDetail / logDetailEn 한꺼번에 채움 */
    private static TreeLogDetail buildTreeLogDetail(SysLogTreeDetailKindCode kind,
                                                    SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return switch (kind) {
            case NODE_CREATE -> new TreeLogDetail(
                    SystemLogActionTypeCode.CREATE,
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.CREATE, nodeType, nodeName, false),
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.CREATE, nodeType, nodeName, true));
            case NODE_DELETE -> new TreeLogDetail(
                    SystemLogActionTypeCode.DELETE,
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.DELETE, nodeType, nodeName, false),
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.DELETE, nodeType, nodeName, true));
            case NODE_NAME_CHANGE, NODE_MOVE, NODE_RESTORE, STAFFING -> new TreeLogDetail(
                    SystemLogActionTypeCode.UPDATE,
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.UPDATE, kind, nodeType, nodeName, false),
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.UPDATE, kind, nodeType, nodeName, true));
        };
    }

    private record TreeLogDetail(SystemLogActionTypeCode actionType, String logDetail, String logDetailEn) {}
}
