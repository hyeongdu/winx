package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeCreateServiceIntegrationTest {

    private static final Long USER_ID = 2L;
    private static final Long BUSINESS_ID = 1L;
    private static final Long PMO_ID = 11L;
    private static final Long MODULE_LEADER_ID = 12L;
    private static final Long MODULE_CONTROLLER_ID = 13L;
    private static final Long BOARD_COACH_ID = 14L;
    private static final Long INITIATIVE_ID = 1L;
    private static final Long MEASURE_OWNER_ID = 15L;

    @Autowired
    private NodeCreateUseCase nodeCreateUseCase;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Local DB create node (module)")
    void createModule_localDb() {
        setAuthentication(USER_ID);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE,
                "Module A",
                NodeType.BUSINESS,
                BUSINESS_ID,
                BUSINESS_ID,
                PMO_ID,
                MODULE_LEADER_ID,
                MODULE_CONTROLLER_ID,
                BOARD_COACH_ID,
                null
        );

        NodeCreateResult result = nodeCreateUseCase.create(command);
        System.out.println("nodeCreateResult=" + result);
    }

    @Test
    @DisplayName("Local DB create node (measure)")
    void createMeasure_localDb() {
        setAuthentication(USER_ID);

        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MEASURE,
                "Measure A",
                NodeType.INITIATIVE,
                INITIATIVE_ID,
                BUSINESS_ID,
                PMO_ID,
                MODULE_LEADER_ID,
                MODULE_CONTROLLER_ID,
                BOARD_COACH_ID,
                MEASURE_OWNER_ID
        );

        NodeCreateResult result = nodeCreateUseCase.create(command);
        System.out.println("nodeCreateResult=" + result);
    }

    private void setAuthentication(Long userId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(String.valueOf(userId),
                "N/A", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
