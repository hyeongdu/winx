package com.lge.winx.biz.measure.nodemeasure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@SpringBootTest
@ActiveProfiles("local")
class NodeMeasureRealizationUseCaseDbTest {

    @Autowired
    private NodeMeasureRealizationUseCase nodeMeasureRealizationUseCase;

    @Test
    @Transactional(readOnly = true)
    void getRealization_logsResponseFromRealDb() throws Exception {
        Long measureId = Long.parseLong(System.getProperty("test.measureId", "55"));

        RealizationSectionResponse response = nodeMeasureRealizationUseCase.getRealization(measureId, "ko");

        Assertions.assertNotNull(response);

        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        log.info("measureId={} realizationResponse={}", measureId, mapper.writeValueAsString(response));
    }
}
