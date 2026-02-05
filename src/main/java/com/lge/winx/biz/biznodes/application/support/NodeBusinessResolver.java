package com.lge.winx.biz.biznodes.application.support;

import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeBusinessPathQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

public final class NodeBusinessResolver {

    private NodeBusinessResolver() {
    }

    public static Long resolveBusinessId(NodeType type, Long id,
            NodeBusinessPathQueryPort nodeBusinessPathQueryPort) {
        if (type == NodeType.BUSINESS) {
            return id;
        }
        if (type == NodeType.FOLDER) {
            return nodeBusinessPathQueryPort.findBusinessIdByFolderId(id)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.MODULE) {
            return nodeBusinessPathQueryPort.findBusinessIdByModuleId(id)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.WORKSTREAM) {
            return nodeBusinessPathQueryPort.findBusinessIdByWorkstreamId(id)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.PROJECT) {
            return nodeBusinessPathQueryPort.findBusinessIdByProjectId(id)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.INITIATIVE) {
            return nodeBusinessPathQueryPort.findBusinessIdByInitiativeId(id)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
    }
}
