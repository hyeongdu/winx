package com.lge.winx.config;

import com.lge.winx.old.feature.common.jwt.JwtAuthenticationFilter;
import com.lge.winx.old.feature.common.jwt.JwtUtil;
import com.lge.winx.old.feature.user.SessionService;
import com.lge.winx.old.feature.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.util.Arrays;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class WebConfig {

    @Value("${cors.allowed-origins:}")
    private String allowedOrigins;

    /**
     * X-Forwarded-* / Forwarded 헤더를 처리해 요청을 원래 클라이언트 기준으로 보이게 함.
     * 적용 후 request.getRemoteAddr()가 실제 클라이언트 IP를 반환함.
     */
    @Bean
    public FilterRegistrationBean<ForwardedHeaderFilter> forwardedHeaderFilterRegistration() {
        FilterRegistrationBean<ForwardedHeaderFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new ForwardedHeaderFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE - 1); // CORS보다 먼저 실행
        return registration;
    }

    private final JwtUtil jwtUtil;

    private final SessionService sessionService;

    private final UserRepository userRepository;

    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        
        // CORS 스펙: allowCredentials(true)일 때는 와일드카드(*)를 사용할 수 없음
        // 명시적으로 허용할 origin을 설정해야 함
        if (allowedOrigins != null && !allowedOrigins.trim().isEmpty()) {
            // 쉼표로 구분된 origin 리스트 파싱
            List<String> origins = Arrays.asList(allowedOrigins.split(","));
            origins.forEach(origin -> config.addAllowedOrigin(origin.trim()));
            config.setAllowCredentials(true);
        } else {
            // allowed-origins가 설정되지 않은 경우 (개발 환경)
            // credentials를 false로 설정하고 와일드카드 사용
            config.addAllowedOriginPattern("*");
            config.setAllowCredentials(false);
        }

        config.addAllowedOriginPattern("http://localhost:3000");
        config.setAllowCredentials(true);
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        source.registerCorsConfiguration("/**", config);

        FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new CorsFilter(source));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE); // CORS 필터를 가장 먼저 실행
        return registration;
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        // Spring will automatically process @Autowired fields on this bean
        return new JwtAuthenticationFilter(jwtUtil, sessionService, userRepository);
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter jwtAuthenticationFilter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(jwtAuthenticationFilter);
        // Manual registration via FilterRegistrationBean (filter is not annotated with @Component to prevent duplicate registration)
        registration.setEnabled(true);
        // URL pattern is relative to context-path (/api/be/), so use /v1/* to match all
        // API endpoints
        registration.addUrlPatterns("/v1/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 1); // CORS 필터 이후에 실행
        return registration;
    }
}
