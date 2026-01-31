package com.lge.winx.shared.contextinfo;


import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

//TODO: 논의후 데이터 추가 필요
public class ContextInfoUtil {

    // 요청 로그인 아이디
    public static String getContextMemberNoToString() {
        return (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    // 요청 로그인 아이디 - long 타입
    public static Long getContextMemberNoToLong() {
        String userId = getContextMemberNoToString();
        if (userId == null || userId.isBlank()) return null;
        try {
            return Long.parseLong(userId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // 요청 로그인 정보
    public static ContextUser getContextUser() {

        String id = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();

        return new ContextUser(id);
    }


    // 컨텍스트 헤더 정보
    public static HttpHeaders getContextHeader() {
        HttpServletRequest servletRequest =
                ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        String authHeader = servletRequest.getHeader(HttpHeaders.AUTHORIZATION);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        return headers;
    }
}
