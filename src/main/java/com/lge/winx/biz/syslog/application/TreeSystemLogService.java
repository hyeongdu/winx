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
        SystemLogActionTypeCode actionType = toActionType(kind);
        String logDetail = buildLogDetail(kind, actionType, nodeType, nodeName);
        SystemLogSaveCommand command = SystemLogSaveCommand.builder()
                .nodeBusinessId(nodeBusinessId)
                .nodeMeasureId(nodeMeasureId)
                .systemLogActionTypeCode(actionType.getCode())
                .systemLogMenuTypeCode(SystemLogMenuTypeCode.TREE.getCode())
                .logDetail(logDetail)
                .regId(regId)
                .build();
        saveSystemLogUseCase.save(command);
    }

    private static SystemLogActionTypeCode toActionType(SysLogTreeDetailKindCode kind) {
        return switch (kind) {
            case NODE_CREATE -> SystemLogActionTypeCode.CREATE;
            case NODE_DELETE -> SystemLogActionTypeCode.DELETE;
            case NODE_NAME_CHANGE, NODE_MOVE, NODE_RESTORE, STAFFING -> SystemLogActionTypeCode.UPDATE;
        };
    }

    private static String buildLogDetail(SysLogTreeDetailKindCode kind, SystemLogActionTypeCode actionType,
                                        SysLogTreeNodeTypeCode nodeType, String nodeName) {
        return switch (kind) {
            case NODE_CREATE -> SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.CREATE, nodeType, nodeName);
            case NODE_DELETE -> SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.DELETE, nodeType, nodeName);
            case NODE_NAME_CHANGE, NODE_MOVE, NODE_RESTORE, STAFFING ->
                    SystemLogDetailBuilder.build(SystemLogMenuTypeCode.TREE, SystemLogActionTypeCode.UPDATE, kind, nodeType, nodeName);
        };
    }
}
