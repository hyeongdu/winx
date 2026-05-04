package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureSpecificationHistoryServiceTest {

    @Mock
    private NodeMeasureRepository nodeMeasureRepository;

    @Mock
    private NodeMeasureSpecificationHistoryQueryRepository nodeMeasureSpecificationHistoryQueryRepository;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @InjectMocks
    private NodeMeasureSpecificationHistoryService nodeMeasureSpecificationHistoryService;

    @Test
    void getHistory_mapsMeasureFields() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setNodeBusinessId(99L);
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
                10L,
                11L,
                LocalDateTime.now(),
                "tester"
        );
        Page<SpecificationHistoryItemResponse> page =
                new PageImpl<>(List.of(raw), PageRequest.of(0, 10), 1);

        doNothing()
                .when(measureSecurityContentAccessEnsureUseCase)
                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
        when(nodeMeasureRepository.findById(1L)).thenReturn(Optional.of(measure));
        when(nodeMeasureSpecificationHistoryQueryRepository.findSpecificationHistory(1L, PageRequest.of(0, 10)))
                .thenReturn(page);
        when(userQueryPort.findAllById(List.of(10L, 11L))).thenReturn(List.of(
                createUser(10L, "Leader"),
                createUser(11L, "Controller")
        ));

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
        assertNotNull(item.getModuleLeader());
        assertNotNull(item.getModuleController());
        assertEquals("Leader", item.getModuleLeader().getName());
        assertEquals("Controller", item.getModuleController().getName());
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }
}
