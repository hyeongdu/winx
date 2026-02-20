package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeTreeQueryServiceIntegrationTest {

    @Autowired
    private NodeTreeQueryUseCase nodeTreeQueryUseCase;

    @Test
    @DisplayName("Local DB lookup for node tree (businessId=1)")
    void getTree_localDb() {
        NodeTreeResponse tree = nodeTreeQueryUseCase.getTree(1L, 2026);
        System.out.println("nodeTree=" + tree);
    }
}
