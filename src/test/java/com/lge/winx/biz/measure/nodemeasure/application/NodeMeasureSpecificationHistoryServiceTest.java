package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureSpecificationHistoryQueryRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureSpecificationHistoryServiceTest {

    @Mock
    private NodeMeasureRepository nodeMeasureRepository;

    @Mock
    private NodeMeasureSpecificationHistoryQueryRepository nodeMeasureSpecificationHistoryQueryRepository;

    @InjectMocks
    private NodeMeasureSpecificationHistoryService nodeMeasureSpecificationHistoryService;

    @Test
    void getHistory_mapsMeasureFields() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setMeasureTypeCode("TYPE01");
        measure.setStartYear(2025);
        measure.setEndYear(2026);

        SpecificationHistoryItemResponse raw = new SpecificationHistoryItemResponse(
                1,
                null,
                null,
                null,
                "FREQ01",
                "CUST01",
                "desc",
                "assumption",
                LocalDateTime.now(),
                "tester"
        );
        Page<SpecificationHistoryItemResponse> page =
                new PageImpl<>(List.of(raw), PageRequest.of(0, 10), 1);

        when(nodeMeasureRepository.findById(1L)).thenReturn(Optional.of(measure));
        when(nodeMeasureSpecificationHistoryQueryRepository.findSpecificationHistory(1L, PageRequest.of(0, 10)))
                .thenReturn(page);

        Page<SpecificationHistoryItemResponse> result =
                nodeMeasureSpecificationHistoryService.getHistory(1L, "ko", PageRequest.of(0, 10));

        SpecificationHistoryItemResponse item = result.getContent().get(0);
        assertNotNull(item.getMeasureTypeCode());
        assertNotNull(item.getPeriodStart());
        assertNotNull(item.getPeriodEnd());

        assertEquals("TYPE01", item.getMeasureTypeCode());
        assertEquals(2025, item.getPeriodStart());
        assertEquals(2026, item.getPeriodEnd());

        assertNotNull(item.getVersion());
        assertNotNull(item.getMeasureFrequencyCode());
        assertNotNull(item.getMeasureCustomizedCode());
        assertNotNull(item.getDescription());
        assertNotNull(item.getAssumptionOfMeasure());
        assertNotNull(item.getUpdatedAt());
        assertNotNull(item.getUpdatedBy());
    }
}
