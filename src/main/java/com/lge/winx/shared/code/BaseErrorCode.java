package com.lge.winx.shared.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum BaseErrorCode {

    // 0 -100 공통
    SUCCESS(0, "성공", HttpStatus.OK),
    ETC_ERROR(1, "기타 에러", HttpStatus.INTERNAL_SERVER_ERROR),
    ERROR_ID_PASSWORD_INVALID(11, "아이디 또는 비밀번호가 올바르지 않습니다.", HttpStatus.UNAUTHORIZED),
    INVALID_REQUEST(12, "요청 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),
    INVALID_ORDER_BY(13, "정렬 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),

    // 100 형두

    // 200 승현

    // 300 수빈
    NODE_BUSINESS_NOT_FOUND(301, "BUSINESS 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_INITIATIVE_NOT_FOUND(302, "INITIATIVE 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    NODE_PARENT_NOT_FOUND(303, "상위 노드 정보를 찾을 수 없습니다.", HttpStatus.BAD_REQUEST),

    ;

    // 메소??
    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}
