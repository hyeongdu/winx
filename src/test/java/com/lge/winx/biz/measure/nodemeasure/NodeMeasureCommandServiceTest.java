package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("local")
class NodeMeasureCommandServiceTest {

    @Autowired
    private NodeMeasureCommandUseCase nodeMeasureCommandUseCase;

    @Autowired
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @Test
    void create_returnsId() {

        Optional<InitiativeContextDto> contextByInitiativeId = initiativeContextQueryPort.findContextByInitiativeId(1L);
        System.out.println("contextByInitiativeId = " + contextByInitiativeId);
        contextByInitiativeId = initiativeContextQueryPort.findContextByInitiativeId(2L);

        System.out.println("contextByInitiativeId = " + contextByInitiativeId);

    }
}
