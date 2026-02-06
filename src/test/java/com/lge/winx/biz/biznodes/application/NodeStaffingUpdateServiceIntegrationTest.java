package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.StaffingUserDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
import com.lge.winx.biz.biznodes.application.dto.NodePathDto;
import com.lge.winx.biz.biznodes.domain.NodeType;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("local")
@Transactional
class NodeStaffingUpdateServiceIntegrationTest {

    private static final Long USER_ID = 2L;
    private static final Long MODULE_ID = 1L;

    @Autowired
    private NodeStaffingContextQueryUseCase nodeStaffingContextQueryUseCase;

    @Autowired
    private NodeStaffingUpdateUseCase nodeStaffingUpdateUseCase;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Local DB staffing update (module)")
    void updateStaffing_localDb() {
        setAuthentication(USER_ID);

        NodeStaffingContextDto context = nodeStaffingContextQueryUseCase.getContext("module", MODULE_ID, "ko");
        NodePathDto path = context.getPath();
        Long businessId = path != null && path.getBusiness() != null ? path.getBusiness().getId() : null;

        StaffingUserDto pmo = context.getStaffing().getPmo();
        StaffingUserDto moduleLeader = context.getStaffing().getModuleLeader();
        StaffingUserDto moduleController = context.getStaffing().getModuleController();
        StaffingUserDto boardCoach = context.getStaffing().getBoardCoach();

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                MODULE_ID,
                NodeType.MODULE,
                businessId,
                pmo != null ? pmo.getId() : null,
                moduleLeader != null ? moduleLeader.getId() : null,
                moduleController != null ? moduleController.getId() : null,
                boardCoach != null ? boardCoach.getId() : null,
                null
        );
        System.out.println("pmo=" + pmo);
        System.out.println("moduleLeader=" + moduleLeader);
        System.out.println("moduleController=" + moduleController);
        System.out.println("boardCoach=" + boardCoach);

        nodeStaffingUpdateUseCase.updateStaffing(command);
        System.out.println("nodeStaffingUpdate=OK");
    }

    private void setAuthentication(Long userId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(String.valueOf(userId),
                "N/A", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
