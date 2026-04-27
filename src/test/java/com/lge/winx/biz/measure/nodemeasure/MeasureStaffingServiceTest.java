package com.lge.winx.biz.measure.nodemeasure;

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
import org.mockito.InjectMocks;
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

    @InjectMocks
    private MeasureStaffingService measureStaffingService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("tester", "N/A"));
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
