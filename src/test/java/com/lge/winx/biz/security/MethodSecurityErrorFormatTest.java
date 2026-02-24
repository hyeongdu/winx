package com.lge.winx.biz.security;

import com.lge.winx.config.security.ApiAccessDeniedHandler;
import com.lge.winx.config.security.ApiAuthenticationEntryPoint;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.exception.handler.GlobalExceptionHandler;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MethodSecurityErrorFormatTest.TestAuthzController.class)
@Import({
        MethodSecurityErrorFormatTest.TestSecurityConfig.class,
        ApiAuthenticationEntryPoint.class,
        ApiAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
class MethodSecurityErrorFormatTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequest_returnsStandard401Format() throws Exception {
        mockMvc.perform(get("/v2/test-authz/deny"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(BaseErrorCode.UNAUTHORIZED.getCode()))
                .andExpect(jsonPath("$.msg").exists());
    }

    @Test
    void forbiddenRequest_returnsStandard403Format() throws Exception {
        mockMvc.perform(get("/v2/test-authz/deny")
                        .header("Authorization", basic("tester", "pw")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(BaseErrorCode.ACCESS_DENIED.getCode()))
                .andExpect(jsonPath("$.msg").exists());
    }

    @Test
    void preAuthorizeThrowsCustomApiException_returnsStandard404Format() throws Exception {
        mockMvc.perform(get("/v2/test-authz/not-found")
                        .header("Authorization", basic("tester", "pw")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(BaseErrorCode.NODE_MEASURE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.msg").exists());
    }

    private static String basic(String user, String pass) {
        String token = Base64.getEncoder()
                .encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }

    @RestController
    @RequestMapping("/v2/test-authz")
    static class TestAuthzController {
        private final TestProtectedService service;

        TestAuthzController(TestProtectedService service) {
            this.service = service;
        }

        @GetMapping("/deny")
        ResponseEntity<String> deny() {
            service.denyByPolicy();
            return ResponseEntity.ok("ok");
        }

        @GetMapping("/not-found")
        ResponseEntity<String> notFound() {
            service.throwNotFoundByPolicy();
            return ResponseEntity.ok("ok");
        }
    }

    static class TestProtectedService {

        @PreAuthorize("@authzService.deny()")
        public void denyByPolicy() {
        }

        @PreAuthorize("@authzService.throwNotFound()")
        public void throwNotFoundByPolicy() {
        }
    }

    static class TestAuthzService {
        public boolean deny() {
            return false;
        }

        public boolean throwNotFound() {
            throw new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
        }
    }

    @TestConfiguration
    @EnableMethodSecurity
    static class TestSecurityConfig {

        @Bean
        SecurityFilterChain testSecurityFilterChain(HttpSecurity http,
                ApiAuthenticationEntryPoint authenticationEntryPoint,
                ApiAccessDeniedHandler accessDeniedHandler) throws Exception {
            return http
                    .csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                    .httpBasic(httpBasic -> {
                    })
                    .exceptionHandling(ex -> ex
                            .authenticationEntryPoint(authenticationEntryPoint)
                            .accessDeniedHandler(accessDeniedHandler))
                    .build();
        }

        @Bean
        UserDetailsService userDetailsService() {
            return new InMemoryUserDetailsManager(
                    User.withUsername("tester")
                            .password("pw")
                            .roles("USER")
                            .build());
        }

        @Bean
        PasswordEncoder passwordEncoder() {
            return NoOpPasswordEncoder.getInstance();
        }

        @Bean("authzService")
        TestAuthzService authzService() {
            return new TestAuthzService();
        }

        @Bean
        TestProtectedService testProtectedService() {
            return new TestProtectedService();
        }
    }
}
