package com.lge.winx.biz.biznodes.domain;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

public enum NodeDeleteTableCode {
    FOLDER("00", NodeType.FOLDER),
    MODULE("01", NodeType.MODULE),
    WORKSTREAM("02", NodeType.WORKSTREAM),
    PROJECT("03", NodeType.PROJECT),
    INITIATIVE("04", NodeType.INITIATIVE),
    MEASURE("05", NodeType.MEASURE);

    private final String code;
    private final NodeType type;

    NodeDeleteTableCode(String code, NodeType type) {
        this.code = code;
        this.type = type;
    }

    public String code() {
        return code;
    }

    public NodeType type() {
        return type;
    }

    public static NodeDeleteTableCode from(NodeType type) {
        for (NodeDeleteTableCode value : values()) {
            if (value.type == type) {
                return value;
            }
        }
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unsupported nodeType: " + type.value());
    }

    public static NodeDeleteTableCode fromCode(String code) {
        for (NodeDeleteTableCode value : values()) {
            if (value.code.equals(code)) {
                return value;
            }
        }
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unsupported nodeDeleteTableCode: " + code);
    }
}
