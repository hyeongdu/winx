package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationMeasureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NodeMeasureQueryController.class)
@AutoConfigureMockMvc(addFilters = false)
class NodeMeasureQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NodeMeasureListUseCase nodeMeasureListUseCase;

    @MockBean
    private NodeMeasureDetailUseCase nodeMeasureDetailUseCase;

    @MockBean
    private NodeMeasureSpecificationUseCase nodeMeasureSpecificationUseCase;

    @MockBean
    private NodeMeasureSpecificationMeasureUseCase nodeMeasureSpecificationMeasureUseCase;

    @MockBean
    private NodeMeasureSpecificationHistoryUseCase nodeMeasureSpecificationHistoryUseCase;

    @MockBean
    private NodeMeasureExecutionUseCase nodeMeasureExecutionUseCase;

    @MockBean
    private NodeMeasureRealizationUseCase nodeMeasureRealizationUseCase;

    @Test
    void getMeasures_withoutBusinessId_returnsBadRequest() throws Exception {
        mockMvc.perform(get("/v2/measure/node-measures"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMeasures_withBusinessId_returnsOk() throws Exception {
        mockMvc.perform(get("/v2/measure/node-measures")
                        .param("businessId", "1"))
                .andExpect(status().isOk());
    }
}
