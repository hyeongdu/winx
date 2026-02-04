package com.lge.winx.biz.biznodes.domain;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Locale;

public enum NodeType {
    BUSINESS("business"),
    FOLDER("folder"),
    MODULE("module"),
    WORKSTREAM("workstream"),
    PROJECT("project"),
    INITIATIVE("initiative"),
    MEASURE("measure");

    private final String value;

    NodeType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static NodeType from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeType is required.");
        }
        String normalized = raw.toLowerCase(Locale.ROOT);
        for (NodeType type : values()) {
            if (type.value.equals(normalized)) {
                return type;
            }
        }
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unsupported nodeType: " + raw);
    }
}
