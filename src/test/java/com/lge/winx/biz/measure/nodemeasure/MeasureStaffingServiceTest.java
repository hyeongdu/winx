package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.biznodes.application.NodeStaffingPolicyValidator;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.biz.measure.nodemeasure.application.MeasureStaffingService;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeasureStaffingServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private com.lge.winx.account.access.application.port.CandidateQueryUseCase candidateQueryUseCase;

    private NodeStaffingPolicyValidator nodeStaffingPolicyValidator;

    private MeasureStaffingService measureStaffingService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("tester", "N/A"));
        nodeStaffingPolicyValidator = org.mockito.Mockito.spy(new NodeStaffingPolicyValidator(candidateQueryUseCase));
        measureStaffingService = new MeasureStaffingService(
                nodeMeasureQueryPort,
                nodeMeasureCommandPort,
                nodeStaffingPolicyValidator
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void updateStaffing_updatesWhenValid() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(100L);

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));
        when(candidateQueryUseCase.isEligibleForStaffing(1L, 100L, CandidateType.PMO)).thenReturn(true);
        when(candidateQueryUseCase.isEligibleForStaffing(2L, 100L, CandidateType.MODULE_LEADER)).thenReturn(true);
        when(candidateQueryUseCase.isEligibleForStaffing(3L, 100L, CandidateType.MODULE_CONTROLLER)).thenReturn(true);
        when(candidateQueryUseCase.isEligibleForStaffing(4L, 100L, CandidateType.BOARD_COACH)).thenReturn(true);

        measureStaffingService.updateStaffing(
                10L,
                100L,
                true,
                1L,
                2L,
                3L,
                4L
        );

        verify(nodeMeasureCommandPort).updateStaffing(
                10L,
                true,
                1L,
                2L,
                3L,
                4L,
                "tester"
        );
    }


    @Test
    void updateStaffing_skipsWhenNothingChanged() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(100L);
        measure.setIsAuthInheritanceDetached(true);
        measure.setPmoId(1L);
        measure.setModuleLeaderId(2L);
        measure.setModuleControllerId(3L);
        measure.setBoardCoachId(4L);

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

        measureStaffingService.updateStaffing(
                10L,
                100L,
                true,
                1L,
                2L,
                3L,
                4L
        );

        verify(nodeMeasureCommandPort, never()).updateStaffing(
                anyLong(), org.mockito.ArgumentMatchers.any(), anyLong(), anyLong(), anyLong(), anyLong(), eq("tester"));
    }

    @Test
    void updateStaffing_throwsWhenDuplicateRoles() {
        assertThatThrownBy(() -> measureStaffingService.updateStaffing(
                10L,
                100L,
                true,
                1L,
                1L,
                3L,
                4L
        )).isInstanceOf(CustomApiException.class);

        verify(nodeMeasureCommandPort, never()).updateStaffing(
                anyLong(), org.mockito.ArgumentMatchers.any(), anyLong(), anyLong(), anyLong(), anyLong(), eq("tester"));
    }

    @Test
    void updateStaffing_throwsWhenBusinessMismatch() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(200L);

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> measureStaffingService.updateStaffing(
                10L,
                100L,
                true,
                1L,
                2L,
                3L,
                4L
        )).isInstanceOf(CustomApiException.class);

        verify(nodeMeasureCommandPort, never()).updateStaffing(
                anyLong(), org.mockito.ArgumentMatchers.any(), anyLong(), anyLong(), anyLong(), anyLong(), eq("tester"));
    }


    @Test
    void updateStaffing_throwsWhenInheritedAndStaffingChanged() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(100L);
        measure.setPmoId(11L);
        measure.setModuleLeaderId(12L);
        measure.setModuleControllerId(13L);
        measure.setBoardCoachId(14L);
        measure.setIsAuthInheritanceDetached(false);

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> measureStaffingService.updateStaffing(
                10L,
                100L,
                false,
                1L,
                2L,
                3L,
                4L
        )).isInstanceOf(CustomApiException.class)
                .hasFieldOrPropertyWithValue("errorCode", com.lge.winx.shared.code.BaseErrorCode.NODE_STAFFING_UPDATE_NOT_ALLOWED_WHEN_INHERITED);

        verify(nodeMeasureCommandPort, never()).updateStaffing(
                anyLong(), org.mockito.ArgumentMatchers.any(), anyLong(), anyLong(), anyLong(), anyLong(), eq("tester"));
    }

    @Test
    void updateStaffing_throwsWhenInitiativeIsTmp() {
        NodeInitiative initiative = org.mockito.Mockito.mock(NodeInitiative.class);
        when(initiative.getIsTmp()).thenReturn(true);

        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(100L);
        measure.setNodeInitiative(initiative);

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> measureStaffingService.updateStaffing(
                10L,
                100L,
                true,
                1L,
                2L,
                3L,
                4L
        )).isInstanceOf(CustomApiException.class);

        verify(nodeMeasureCommandPort, never()).updateStaffing(
                anyLong(), org.mockito.ArgumentMatchers.any(), anyLong(), anyLong(), anyLong(), anyLong(), eq("tester"));
    }
}
