package com.lge.winx.shared.exception.handler;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.res.BaseResDto;
import com.lge.winx.shared.exception.CustomApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(CustomApiException.class)
    public ResponseEntity<Object> handleCustomApiException(CustomApiException e, HttpServletRequest req) {
        logException(req, e.getErrorCode(), e);
        BaseErrorCode errorCode = e.getErrorCode();
        return new ResponseEntity<>(BaseResDto.error(errorCode, e.getMessage()), errorCode.getHttpStatus());
    }

    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<Object> handleAuthorizationDeniedException(AuthorizationDeniedException e, HttpServletRequest req) {
        logExceptionWithoutStackTrace(req, BaseErrorCode.ACCESS_DENIED, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ACCESS_DENIED),
                BaseErrorCode.ACCESS_DENIED.getHttpStatus());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDeniedException(AccessDeniedException e, HttpServletRequest req) {
        logExceptionWithoutStackTrace(req, BaseErrorCode.ACCESS_DENIED, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ACCESS_DENIED),
                BaseErrorCode.ACCESS_DENIED.getHttpStatus());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthenticationException(AuthenticationException e, HttpServletRequest req) {
        logExceptionWithoutStackTrace(req, BaseErrorCode.UNAUTHORIZED, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.UNAUTHORIZED),
                BaseErrorCode.UNAUTHORIZED.getHttpStatus());
    }

    @ExceptionHandler({ RuntimeException.class })
    public ResponseEntity<Object> handleRuntimeException(Exception e, HttpServletRequest req) {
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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpServletRequest req) {
        BaseErrorCode errorCode = BaseErrorCode.INVALID_REQUEST;
        logException(req, errorCode, e);
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> errorCode.getValue() + " [" + err.getField() + ": " + err.getDefaultMessage() + "]")
                .orElse(errorCode.getValue());
        return new ResponseEntity<>(BaseResDto.error(errorCode, msg), errorCode.getHttpStatus());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e, HttpServletRequest req) {
        logExceptionWithoutStackTrace(req, BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED, e);
        return new ResponseEntity<>(BaseResDto.error(BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED),
                BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED.getHttpStatus());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest req) {
        BaseErrorCode errorCode = BaseErrorCode.INVALID_REQUEST;
        logExceptionWithoutStackTrace(req, errorCode, e);
        return new ResponseEntity<>(BaseResDto.error(errorCode, e.getMessage()), errorCode.getHttpStatus());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Object> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        BaseErrorCode errorCode = BaseErrorCode.METHOD_NOT_ALLOWED;
        logExceptionWithoutStackTrace(req, errorCode, e);
        return new ResponseEntity<>(BaseResDto.error(errorCode, e.getMessage()), errorCode.getHttpStatus());
    }

    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Object> handleHttpMediaTypeNotSupportedException(org.springframework.web.HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        BaseErrorCode errorCode = BaseErrorCode.UNSUPPORTED_MEDIA_TYPE;
        logExceptionWithoutStackTrace(req, errorCode, e);
        return new ResponseEntity<>(BaseResDto.error(errorCode, e.getMessage()), errorCode.getHttpStatus());
    }

    private void logException(HttpServletRequest request, BaseErrorCode errorCode, Exception e) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        log.error("uri={} method={} code={} message={}", uri, method, errorCode.name(), e.getMessage(), e);
    }

    private void logExceptionWithoutStackTrace(HttpServletRequest request, BaseErrorCode errorCode, Exception e) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        log.error("uri={} method={} code={} message={}", uri, method, errorCode.name(), e.getMessage());
    }
}
