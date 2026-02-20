package com.lge.winx.fileserver.shared.exception;

import com.lge.winx.fileserver.shared.code.BaseErrorCode;
import lombok.Getter;

@Getter
public class CustomApiException extends RuntimeException {

    private final BaseErrorCode errorCode;

    public CustomApiException(BaseErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public CustomApiException(BaseErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
