package com.lge.winx.biz.biznodes.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStaffingUseCase;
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
class NodeStaffingUpdateServiceTest {

    @Mock
    private NodeStaffingUpdatePort nodeStaffingUpdatePort;
    @Mock
    private UserExistenceUseCase userExistenceUseCase;
    @Mock
    private UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    @Mock
    private MeasureStaffingUseCase measureStaffingUseCase;
    @Mock
    private MeasureImpactQueryUseCase measureImpactQueryUseCase;

    @InjectMocks
    private NodeStaffingUpdateService nodeStaffingUpdateService;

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
    void updateInitiative_ineligibleStaffing_throwsUnauthorized() {
        NodeInitiative initiative = org.mockito.Mockito.mock(NodeInitiative.class);
        when(initiative.getNodeBusinessId()).thenReturn(1L);
        when(nodeStaffingUpdatePort.findInitiativeById(30L)).thenReturn(Optional.of(initiative));

        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                30L, NodeType.INITIATIVE, 1L, 11L, 12L, 13L, 14L);

        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(11L), eq(1L), eq(5))).thenReturn(true);
        when(userBusinessRoleQueryUseCase.isEligibleForStaffing(eq(12L), eq(1L), eq(4))).thenReturn(false);

        CustomApiException ex = assertThrows(
                CustomApiException.class,
                () -> nodeStaffingUpdateService.updateStaffing(command));

        assertEquals(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED, ex.getErrorCode());
        verify(initiative, never()).changeStaffing(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any());
    }
}
