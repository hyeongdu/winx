package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.application.MeasureDeleteService;
import com.lge.winx.biz.measure.nodemeasure.application.MeasureRestoreService;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeasureDeleteRestoreServiceTest {

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @InjectMocks
    private MeasureDeleteService measureDeleteService;

    @InjectMocks
    private MeasureRestoreService measureRestoreService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1", null));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.empty());
        assertThrows(CustomApiException.class, () -> measureDeleteService.delete(1L, 1L));
    }

    @Test
    void delete_throwsWhenBusinessMismatch() {
        NodeMeasure measure = createMeasure(2L, true);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        assertThrows(CustomApiException.class, () -> measureDeleteService.delete(1L, 1L));
    }

    @Test
    void delete_throwsWhenAlreadyInactive() {
        NodeMeasure measure = createMeasure(1L, false);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        assertThrows(CustomApiException.class, () -> measureDeleteService.delete(1L, 1L));
    }

    @Test
    void delete_success() {
        NodeMeasure measure = createMeasure(1L, true);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));

        measureDeleteService.delete(1L, 1L);

        verify(nodeMeasureCommandPort).updateIsActive(1L, 1L, false, "1");
    }

    @Test
    void restore_throwsWhenNotFound() {
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.empty());
        assertThrows(CustomApiException.class, () -> measureRestoreService.restore(1L, 1L));
    }

    @Test
    void restore_throwsWhenBusinessMismatch() {
        NodeMeasure measure = createMeasure(2L, false);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        assertThrows(CustomApiException.class, () -> measureRestoreService.restore(1L, 1L));
    }

    @Test
    void restore_throwsWhenAlreadyActive() {
        NodeMeasure measure = createMeasure(1L, true);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));
        assertThrows(CustomApiException.class, () -> measureRestoreService.restore(1L, 1L));
    }

    @Test
    void restore_success() {
        NodeMeasure measure = createMeasure(1L, false);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(measure));

        measureRestoreService.restore(1L, 1L);

        verify(nodeMeasureCommandPort).updateIsActive(1L, 1L, true, "1");
    }

    private NodeMeasure createMeasure(Long businessId, boolean isActive) {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setNodeBusinessId(businessId);
        measure.setIsActive(isActive);
        return measure;
    }
}