package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureYearRangeResponse;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureYearRangeServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @InjectMocks
    private NodeMeasureYearRangeService nodeMeasureYearRangeService;

    @Test
    void getYearRange_returnsRange() {
        when(nodeMeasureQueryPort.findYearRangeByBusinessId(10L))
                .thenReturn(Optional.of(new NodeMeasureYearRangeDto(2011, 2024)));

        NodeMeasureYearRangeResponse response = nodeMeasureYearRangeService.getYearRange(10L);

        assertEquals(2011, response.getMinYear());
        assertEquals(2024, response.getMaxYear());
    }

    @Test
    void getYearRange_throwsWhenBusinessIdIsNull() {
        assertThrows(CustomApiException.class, () -> nodeMeasureYearRangeService.getYearRange(null));
    }

    @Test
    void getYearRange_throwsWhenNoData() {
        when(nodeMeasureQueryPort.findYearRangeByBusinessId(10L))
                .thenReturn(Optional.empty());

        assertThrows(CustomApiException.class, () -> nodeMeasureYearRangeService.getYearRange(10L));
    }
}
