package com.lge.winx.fileserver.shared.code;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum BaseErrorCode {
    SUCCESS(0, "성공", HttpStatus.OK),
    ETC_ERROR(1, "기타 에러", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_REQUEST(12, "요청 데이터를 확인해 주세요.", HttpStatus.BAD_REQUEST),

    ATTACHMENT_NOT_FOUND(1001, "첨부파일 정보를 찾을 수 없습니다.", HttpStatus.NOT_FOUND),
    ATTACHMENT_FORBIDDEN(1002, "첨부파일 삭제 권한이 없습니다.", HttpStatus.FORBIDDEN),
    ATTACHMENT_INVALID_EXTENSION(1003, "허용되지 않은 파일 확장자입니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_FILE_COUNT_EXCEEDED(1004, "업로드 파일 개수 제한을 초과했습니다.", HttpStatus.BAD_REQUEST),
    ATTACHMENT_STORE_FAILED(1005, "파일 저장에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR),
    ATTACHMENT_DOWNLOAD_FAILED(1006, "파일 다운로드에 실패했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String value;
    private final HttpStatus httpStatus;
}
