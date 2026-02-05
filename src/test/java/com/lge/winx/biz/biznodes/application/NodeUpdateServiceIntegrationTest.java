package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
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
class NodeUpdateServiceIntegrationTest {

    private static final Long USER_ID = 2L;
    private static final Long BUSINESS_ID = 1L;
    private static final Long MODULE_ID = 1L;

    @Autowired
    private NodeUpdateUseCase nodeUpdateUseCase;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Local DB update node name (module)")
    void updateModuleName_localDb() {
        setAuthentication(USER_ID);

        NodeUpdateCommand command = new NodeUpdateCommand(
                MODULE_ID,
                NodeType.MODULE,
                BUSINESS_ID,
                "Module A (Renamed)"
        );

        NodeUpdateResult result = nodeUpdateUseCase.update(command);
        System.out.println("nodeUpdateResult=" + result);
    }

    private void setAuthentication(Long userId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(String.valueOf(userId),
                "N/A", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
