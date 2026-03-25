package com.lge.winx.account.user.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.persistence.entity.Department;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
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

    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Mock
    private ComCodeQueryPort comCodeQueryPort;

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
    @DisplayName("유저 조회 성공 시 userName, departmentName(ko) 반환")
    void getUserInfo_success_ko() {
        User user = new User();
        user.setName("홍길동");
        user.setDepartmentCode("D001");
        when(userQueryPort.findById(IF_USER_ID)).thenReturn(Optional.of(user));

        Department department = new Department();
        department.setCode("D001");
        department.setName("개발부");
        department.setNameEn("Development");
        when(comCodeQueryPort.findDepartmentByCode("D001")).thenReturn(Optional.of(department));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(IF_USER_ID)).thenReturn(false);

        UserInfoResponse result = userInfoQueryService.getUserInfo("ko");

        assertThat(result.userName()).isEqualTo("홍길동");
        assertThat(result.departmentName()).isEqualTo("개발부");
        assertThat(result.isAdmin()).isFalse();
    }

    @Test
    @DisplayName("lang=en 이면 departmentName 영문으로 반환")
    void getUserInfo_success_en() {
        User user = new User();
        user.setName("홍길동");
        user.setDepartmentCode("D001");
        when(userQueryPort.findById(IF_USER_ID)).thenReturn(Optional.of(user));

        Department department = new Department();
        department.setCode("D001");
        department.setName("개발부");
        department.setNameEn("Development");
        when(comCodeQueryPort.findDepartmentByCode("D001")).thenReturn(Optional.of(department));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(IF_USER_ID)).thenReturn(false);

        UserInfoResponse result = userInfoQueryService.getUserInfo("en");

        assertThat(result.departmentName()).isEqualTo("Development");
    }

    @Test
    @DisplayName("유저가 존재하지 않으면 빈값 반환")
    void getUserInfo_userNotFound_returnsEmpty() {
        when(userQueryPort.findById(IF_USER_ID)).thenReturn(Optional.empty());

        UserInfoResponse result = userInfoQueryService.getUserInfo("ko");

        assertThat(result.userName()).isNull();
        assertThat(result.departmentName()).isNull();
        assertThat(result.isAdmin()).isFalse();
    }
}
