package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.application.MeasureNameUpdateService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MeasureNameUpdateServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @InjectMocks
    private MeasureNameUpdateService measureNameUpdateService;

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
    void updateName_updatesWhenUnique() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setNodeBusinessId(100L);
        measure.setName("Old Name");

        when(nodeMeasureQueryPort.findById(10L)).thenReturn(Optional.of(measure));
        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(100L, "New Name")).thenReturn(false);

        measureNameUpdateService.updateName(100L, 10L, "New Name");

        verify(nodeMeasureCommandPort).updateName(10L, "New Name", "tester");
    }

    @Test
    void updateName_throwsWhenDuplicate() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(11L);
        measure.setNodeBusinessId(100L);
        measure.setName("Old Name");

        when(nodeMeasureQueryPort.findById(11L)).thenReturn(Optional.of(measure));
        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(100L, "Duplicated")).thenReturn(true);

        assertThatThrownBy(() -> measureNameUpdateService.updateName(100L, 11L, "Duplicated"))
                .isInstanceOf(CustomApiException.class);

        verify(nodeMeasureCommandPort, never()).updateName(eq(11L), anyString(), anyString());
    }

    @Test
    void updateName_throwsWhenBusinessIdMismatch() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(12L);
        measure.setNodeBusinessId(200L);
        measure.setName("Old Name");

        when(nodeMeasureQueryPort.findById(12L)).thenReturn(Optional.of(measure));

        assertThatThrownBy(() -> measureNameUpdateService.updateName(100L, 12L, "New Name"))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining("businessId mismatch");

        verify(nodeMeasureCommandPort, never()).updateName(eq(12L), anyString(), anyString());
    }
}
