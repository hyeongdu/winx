package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureCommandService;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NodeMeasureCommandServiceUnitTest {

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @Mock
    private MeasureLogCommandPort measureLogCommandPort;

    @Mock
    private TrackingIdGenerator trackingIdGenerator;

    @Mock
    private TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @InjectMocks
    private NodeMeasureCommandService nodeMeasureCommandService;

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
    void create_throwsWhenSameBusinessIdAndNameExists() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setInitiativeId(10L);
        request.setName("Duplicate Measure");
        request.setMeasureOwnerId(2L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(10L, "Duplicate Measure"))
                .thenReturn(true);

        assertThrows(CustomApiException.class, () -> nodeMeasureCommandService.create(request));
    }

    @Test
    void create_whenInitiativeIdNull_appliesTempContext() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setName("Measure A");
        request.setMeasureOwnerId(2L);

        InitiativeContextDto tempContext = new InitiativeContextDto();
        tempContext.setModuleId(11L);
        tempContext.setWorkstreamId(12L);
        tempContext.setProjectId(13L);
        tempContext.setInitiativeId(14L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(null, "Measure A"))
                .thenReturn(false);
        when(tempInitiativeContextQueryUseCase.getTempContext(1L))
                .thenReturn(tempContext);
        when(trackingIdGenerator.generate()).thenReturn("M00001");
        when(nodeMeasureCommandPort.save(any(), anyString())).thenReturn(100L);
        when(nodeMeasureHistoryCommandPort.save(any(), anyString())).thenReturn(200L);

        nodeMeasureCommandService.create(request);

        verify(tempInitiativeContextQueryUseCase).getTempContext(1L);
        verify(nodeMeasureCommandPort).save(any(), anyString());
    }

    @Test
    void create_whenInitiativePresent_andContextMismatch_throws() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setModuleId(11L);
        request.setWorkstreamId(12L);
        request.setProjectId(13L);
        request.setInitiativeId(14L);
        request.setName("Measure B");
        request.setMeasureOwnerId(2L);

        InitiativeContextDto context = new InitiativeContextDto();
        context.setBusinessId(999L);
        context.setModuleId(11L);
        context.setWorkstreamId(12L);
        context.setProjectId(13L);
        context.setInitiativeId(14L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(14L, "Measure B"))
                .thenReturn(false);
        when(initiativeContextQueryPort.findContextByInitiativeId(14L))
                .thenReturn(Optional.of(context));

        assertThrows(CustomApiException.class, () -> nodeMeasureCommandService.create(request));
    }

    @Test
    void create_success() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setModuleId(11L);
        request.setWorkstreamId(12L);
        request.setProjectId(13L);
        request.setInitiativeId(14L);
        request.setName("Measure C");
        request.setMeasureOwnerId(2L);

        InitiativeContextDto context = new InitiativeContextDto();
        context.setBusinessId(1L);
        context.setModuleId(11L);
        context.setWorkstreamId(12L);
        context.setProjectId(13L);
        context.setInitiativeId(14L);

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(14L, "Measure C"))
                .thenReturn(false);
        when(initiativeContextQueryPort.findContextByInitiativeId(14L))
                .thenReturn(Optional.of(context));
        when(trackingIdGenerator.generate()).thenReturn("M00002");
        when(nodeMeasureCommandPort.save(any(), anyString())).thenReturn(100L);
        when(nodeMeasureHistoryCommandPort.save(any(), anyString())).thenReturn(200L);

        nodeMeasureCommandService.create(request);

        verify(nodeMeasureCommandPort).save(any(), anyString());
        verify(nodeMeasureHistoryCommandPort).save(any(), anyString());
        verify(measureLogCommandPort).save(eq(100L), anyString(), anyString(), anyString(), eq(200L));
    }
}
