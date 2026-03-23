package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class NodeCreateServiceTest {

    @Mock
    private NodeCreatePort nodeCreatePort;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    @Mock
    private NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    @Mock
    private InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    @InjectMocks
    private NodeCreateService nodeCreateService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("100", "N/A", Collections.emptyList()));

        User admin = new User();
        admin.setIfUserId(100L);
        admin.setUseFlag("Y");
        when(userExistenceUseCase.findById(100L)).thenReturn(Optional.of(admin));
        when(userBusinessRoleQueryUseCase.isSystemAdmin(100L)).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createModule_validStaffingEligibility_success() {
        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE, "M-1", NodeType.BUSINESS, 1L, 1L,
                11L, 12L, 13L, 14L, null);

        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(11L), eq(1L), eq(5))).thenReturn(true);
        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(12L), eq(1L), eq(4))).thenReturn(true);
        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(13L), eq(1L), eq(3))).thenReturn(true);
        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(14L), eq(1L), eq(1))).thenReturn(true);
        when(nodeCreatePort.saveModule(org.mockito.ArgumentMatchers.any())).thenReturn(500L);

        NodeCreateResult result = nodeCreateService.create(command);

        assertEquals(500L, result.getId());
        verify(userBusinessRoleQueryUseCase).isEligibleForStaffing(11L, 1L, 5);
        verify(userBusinessRoleQueryUseCase).isEligibleForStaffing(12L, 1L, 4);
        verify(userBusinessRoleQueryUseCase).isEligibleForStaffing(13L, 1L, 3);
        verify(userBusinessRoleQueryUseCase).isEligibleForStaffing(14L, 1L, 1);
    }

    @Test
    void createModule_ineligibleStaffing_throwsUnauthorized() {
        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.MODULE, "M-1", NodeType.BUSINESS, 1L, 1L,
                11L, 12L, 13L, 14L, null);

        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(11L), eq(1L), eq(5))).thenReturn(false);

        CustomApiException ex = assertThrows(CustomApiException.class, () -> nodeCreateService.create(command));
        assertEquals(BaseErrorCode.NODE_CREATE_UNAUTHORIZED, ex.getErrorCode());
    }
}
