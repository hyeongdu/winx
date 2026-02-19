package com.lge.winx.fileserver.shared.exception.handler;

import com.lge.winx.fileserver.shared.code.BaseErrorCode;
import com.lge.winx.fileserver.shared.exception.CustomApiException;
import com.lge.winx.fileserver.shared.res.BaseResDto;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice(basePackages = {
        "com.lge.winx.attachment",
        "com.lge.winx.fileserver"
})
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(CustomApiException.class)
    public ResponseEntity<Object> handleCustomApiException(CustomApiException e, HttpServletRequest req) {
        logException(req, e.getErrorCode(), e);
        BaseErrorCode errorCode = e.getErrorCode();
        return new ResponseEntity<>(BaseResDto.error(errorCode, e.getMessage()), errorCode.getHttpStatus());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgumentException(IllegalArgumentException e, HttpServletRequest req) {
        logException(req, BaseErrorCode.INVALID_REQUEST, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.INVALID_REQUEST, e.getMessage()),
                BaseErrorCode.INVALID_REQUEST.getHttpStatus());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Object> handleRuntimeException(RuntimeException e, HttpServletRequest req) {
        logException(req, BaseErrorCode.ETC_ERROR, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ETC_ERROR),
                BaseErrorCode.ETC_ERROR.getHttpStatus());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleException(Exception e, HttpServletRequest req) {
        logException(req, BaseErrorCode.ETC_ERROR, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ETC_ERROR),
                BaseErrorCode.ETC_ERROR.getHttpStatus());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        BaseErrorCode errorCode = BaseErrorCode.INVALID_REQUEST;
        HttpServletRequest servletRequest = (HttpServletRequest) request.resolveReference(WebRequest.REFERENCE_REQUEST);
        if (servletRequest != null) {
            logException(servletRequest, errorCode, e);
        } else {
            log.error("Validation error - uri=unknown method=unknown code={} message={}",
                    errorCode.name(), e.getMessage(), e);
        }
        return new ResponseEntity<>(BaseResDto.error(errorCode), errorCode.getHttpStatus());
    }

    private void logException(HttpServletRequest request, BaseErrorCode errorCode, Exception e) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        log.error("uri={} method={} code={} message={}", uri, method, errorCode.name(), e.getMessage(), e);
    }
}
