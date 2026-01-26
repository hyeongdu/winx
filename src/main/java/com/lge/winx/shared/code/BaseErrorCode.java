package com.lge.winx.shared.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum BaseErrorCode {

    SUCCESS(0, "성공", HttpStatus.OK),
    ERROR_ID_PASSWORD_INVALID(100, "아이디 또는 비밀번호가 올바르지 않습니다.", HttpStatus.UNAUTHORIZED),
    INVALID_REQUEST(400, "요청 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),
    INVALID_ORDER_BY(400, "정렬 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),

    ETC_ERROR(999, "기타 에러", HttpStatus.INTERNAL_SERVER_ERROR)
    ;

    //메소??
    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}


