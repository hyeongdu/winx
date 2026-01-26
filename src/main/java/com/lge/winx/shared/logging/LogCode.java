package com.lge.winx.shared.logging;

public enum LogCode {
    LOG_ERROR_UNEXPECTED_CODE(2,"허용되지 않은 값 (정의되지 않은 Enum 등)"),
    LOG_ERROR_UNEXPECTED_STATE(3,"정의되지 않은 분기값")
    ;

    private final int code;
    private final String value;


    public int getCode() {
        return code;
    }

    public String getValue() {
        return value;
    }

    LogCode(int code, String value) {
        this.code = code;
        this.value = value;
    }

    @Override
    public String toString() {
        return String.format("[error : %d] [msg: %s]", this.code, this.value);
    }

}
