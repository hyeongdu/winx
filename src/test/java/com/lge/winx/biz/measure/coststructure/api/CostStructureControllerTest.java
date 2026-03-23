package com.lge.winx.biz.measure.coststructure.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureAccountQueryUseCase;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureQueryUseCase;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Slf4j
@WithMockUser
@WebMvcTest(CostStructureController.class)
@DisplayName("CostStructureController 테스트")
class CostStructureControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CostStructureQueryUseCase service;

    @MockitoBean
    private CostStructureAccountQueryUseCase accoutService;


    // 정상 케이스

    @Nested
    @DisplayName("GET /v2/cost-structure")
    class GetCostStructureByAccount {

        @Test
        @DisplayName("정상 요청 -> 200 Ok")
        void success_returns200WithBody() throws Exception {

            CostStructureResponse res = CostStructureResponse.builder()
                    .rows(List.of())
                    .build();

            when(
                    service.getCostStructure(any())
            ).thenReturn(res);

            MvcResult result = mockMvc.perform(get("/v2/cost-structure")
                                                          .param("businessId", "1")
                                                          .param("year", "2024"))
                    .andExpect(status().isOk())
                    .andReturn();

            log.info(result.getResponse().getContentAsString());

        }
    }


}