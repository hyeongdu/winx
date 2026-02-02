package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("local")
class NodeMeasureCommandServiceTest {

    @Autowired
    private NodeMeasureCommandUseCase nodeMeasureCommandUseCase;

    @Test
    void create_returnsId() {

    }
}
