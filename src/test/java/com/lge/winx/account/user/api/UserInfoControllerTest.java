package com.lge.winx.account.user.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.lge.winx.account.user.api.dto.UserInfoResponse;
import com.lge.winx.account.user.application.port.UserInfoQueryUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WithMockUser
@WebMvcTest(UserInfoController.class)
@DisplayName("UserInfoController 테스트")
class UserInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserInfoQueryUseCase userInfoQueryUseCase;

    @Nested
    @DisplayName("GET /v2/users/me")
    class GetUserInfo {

        @Test
        @DisplayName("정상 요청 -> 200 OK, userName/departmentName 반환")
        void success_returns200WithBody() throws Exception {
            when(userInfoQueryUseCase.getUserInfo(anyString()))
                    .thenReturn(new UserInfoResponse(1L, "홍길동", "개발부", true));

            mockMvc.perform(get("/v2/users/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.userName").value("홍길동"))
                    .andExpect(jsonPath("$.data.departmentName").value("개발부"))
                    .andExpect(jsonPath("$.data.isAdmin").value(true));
        }
    }

}
