package com.lge.winx.account.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class UserInfoQueryServiceTest {

    @Mock
    private UserQueryPort userQueryPort;

    @InjectMocks
    private UserInfoQueryService userInfoQueryService;

    private static final Long IF_USER_ID = 1L;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(IF_USER_ID), "N/A", Collections.emptyList())
        );
    }

    @Test
    @DisplayName("유저 조회 성공 시 userName, departmentCode 반환")
    void getUserInfo_success() {
        User user = new User();
        user.setUserName("홍길동");
        user.setDepartmentCode("D001");
        when(userQueryPort.findById(IF_USER_ID)).thenReturn(Optional.of(user));

        UserInfoResponse result = userInfoQueryService.getUserInfo();

        assertThat(result.userName()).isEqualTo("홍길동");
        assertThat(result.departmentCode()).isEqualTo("D001");
    }

    @Test
    @DisplayName("유저가 존재하지 않으면 CustomApiException 발생")
    void getUserInfo_userNotFound_throwsException() {
        when(userQueryPort.findById(IF_USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userInfoQueryService.getUserInfo())
                .isInstanceOf(CustomApiException.class);
    }
}
