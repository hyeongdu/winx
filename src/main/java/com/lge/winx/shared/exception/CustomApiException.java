package com.lge.winx.shared.exception;

import com.lge.winx.shared.code.BaseErrorCode;
import lombok.Getter;

@Getter
public class CustomApiException extends RuntimeException{

    private BaseErrorCode errorCode;

    public CustomApiException(BaseErrorCode errorCode) {
        this.errorCode = errorCode;
    }

    public CustomApiException(BaseErrorCode errorCode, String msg)
    {
        super(msg);
        this.errorCode = errorCode;
    }
}
