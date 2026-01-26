package com.lge.winx.shared.advice;

import com.lge.winx.shared.res.BaseResDto;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 성공 응답을 BaseResDto로 감싸 API 응답 형식을 통일합니다.
 */
@RestControllerAdvice(basePackages = "com.lge.winx")
public class BaseResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType,
            Class<? extends HttpMessageConverter<?>> converterType) {

        // old 소스에는 랩퍼를 적용하지 않음
        String packageName = returnType.getContainingClass().getPackageName();
        if (packageName.startsWith("com.lge.winx.old")) {
            return false;
        }

        Class<?> parameterType = returnType.getParameterType();
        if (BaseResDto.class.isAssignableFrom(parameterType)) {
            return false;
        }
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType, ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body == null) {
            return BaseResDto.success();
        }
        if (body instanceof BaseResDto) {
            return body;
        }
        if (body instanceof ResponseEntity<?>) {
            return body;
        }
        if (body instanceof String) {
            return body;
        }
        if (body instanceof Resource) {
            return body;
        }
        return BaseResDto.success(body);
    }
}
