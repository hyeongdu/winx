package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationMeasureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureYearRangeUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSimpleListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionHistoryUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NodeMeasureQueryController.class)
@AutoConfigureMockMvc(addFilters = false)
class NodeMeasureQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NodeMeasureListUseCase nodeMeasureListUseCase;

    @MockitoBean
    private NodeMeasureDetailUseCase nodeMeasureDetailUseCase;

    @MockitoBean
    private NodeMeasureSpecificationUseCase nodeMeasureSpecificationUseCase;

    @MockitoBean
    private NodeMeasureSpecificationMeasureUseCase nodeMeasureSpecificationMeasureUseCase;

    @MockitoBean
    private NodeMeasureSpecificationHistoryUseCase nodeMeasureSpecificationHistoryUseCase;

    @MockitoBean
    private NodeMeasureExecutionUseCase nodeMeasureExecutionUseCase;

    @MockitoBean
    private NodeMeasureRealizationUseCase nodeMeasureRealizationUseCase;

    @MockitoBean
    private NodeMeasureYearRangeUseCase nodeMeasureYearRangeUseCase;

    @MockitoBean
    private NodeMeasureSimpleListUseCase nodeMeasureSimpleListUseCase;

    @MockitoBean
    private TaskExecutionQueryUseCase taskExecutionQueryUseCase;

    @MockitoBean
    private TaskExecutionHistoryUseCase taskExecutionHistoryUseCase;

    @MockitoBean
    private PotentialExecutionQueryUseCase potentialExecutionQueryUseCase;

    @MockitoBean
    private PotentialExecutionHistoryUseCase potentialExecutionHistoryUseCase;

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
