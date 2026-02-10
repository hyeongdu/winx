package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeStaffingContextQueryServiceIntegrationTest {

    private static final Long MODULE_ID = 1L;
    private static final Long BUSINESS_ID = 1L;
    
    @Autowired
    private NodeStaffingContextQueryUseCase nodeStaffingContextQueryUseCase;

    @Test
    @DisplayName("Local DB staffing context 조회 (business)")
    void getStaffingContext_localDb() {
        NodeStaffingContextDto context = nodeStaffingContextQueryUseCase.getContext("business", BUSINESS_ID, "ko");
        System.out.println("nodeStaffingContext=" + context);
    }
}
