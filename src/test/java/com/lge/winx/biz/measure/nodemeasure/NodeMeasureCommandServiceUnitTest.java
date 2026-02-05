package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureCommandService;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureCommandServiceUnitTest {

    @Mock
    private NodeMeasureCommandPort nodeMeasureCommandPort;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private TrackingIdGenerator trackingIdGenerator;

    @InjectMocks
    private NodeMeasureCommandService nodeMeasureCommandService;

    @Test
    void create_throwsWhenSameBusinessIdAndNameExists() {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setBusinessId(1L);
        request.setName("Duplicate Measure");

        when(nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(1L, "Duplicate Measure"))
                .thenReturn(true);

        assertThrows(CustomApiException.class, () -> nodeMeasureCommandService.create(request));
    }

}
