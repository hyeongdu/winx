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


    // SSO ID (JWT claim에서 추출, 필터에서 request attribute로 저장됨)
    public static String getContextSsoId() {
        try {
            Object attrs = RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            HttpServletRequest request = ((ServletRequestAttributes) attrs).getRequest();
            Object ssoId = request.getAttribute("ssoId");
            return ssoId != null ? ssoId.toString() : null;
        } catch (Exception e) {
            return null;
        }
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

    /**
     * 현재 요청(스레드 컨텍스트)의 클라이언트 IP.
     * ForwardedHeaderFilter 적용 시 getRemoteAddr()가 이미 원격 클라이언트 IP를 반환함.
     * 요청 컨텍스트가 없으면 null.
     */
    public static String getClientIp() {
        try {
            Object attrs = RequestContextHolder.getRequestAttributes();
            if (attrs == null) {
                return null;
            }
            HttpServletRequest request = ((ServletRequestAttributes) attrs).getRequest();
            return getClientIpFromRequest(request);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 요청에서 클라이언트 IP 반환.
     * ForwardedHeaderFilter가 등록되어 있으면 getRemoteAddr()가 이미 X-Forwarded-For 등을 반영한 값임.
     */
    public static String getClientIpFromRequest(HttpServletRequest request) {
        return request != null ? request.getRemoteAddr() : null;
    }
}
