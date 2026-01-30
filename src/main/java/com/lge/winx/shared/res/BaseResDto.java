package com.lge.winx.shared.res;

import com.lge.winx.shared.code.BaseErrorCode;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BaseResDto<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> BaseResDto<T> of(BaseErrorCode errorCode, T data) {
        return BaseResDto.<T>builder()
                .code(errorCode.getCode())
                .msg(errorCode.getValue())
                .data(data)
                .build();
    }

    public static <T> BaseResDto<T> success() {
        return BaseResDto.<T>builder()
                .code(BaseErrorCode.SUCCESS.getCode())
                .msg(BaseErrorCode.SUCCESS.getValue())
                .build();
    }

    public static <T> BaseResDto<T> success(T data) {
        return BaseResDto.<T>builder()
                .code(BaseErrorCode.SUCCESS.getCode())
                .msg(BaseErrorCode.SUCCESS.getValue())
                .data(data)
                .build();
    }

    public static BaseResDto<Object> error(BaseErrorCode errorCode) {
        return BaseResDto.builder()
                .code(errorCode.getCode())
                .msg(errorCode.getValue())
                .data(null)
                .build();
    }

    public static BaseResDto<Object> error(BaseErrorCode errorCode, String msg) {
        return BaseResDto.builder()
                .code(errorCode.getCode())
                .msg(msg != null && !msg.isBlank() ? msg : errorCode.getValue())
                .data(null)
                .build();
    }
}
