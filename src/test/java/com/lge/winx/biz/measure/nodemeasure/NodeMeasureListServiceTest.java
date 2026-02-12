package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureListApprovalInfoUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureListService;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureTaskBriefDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import lombok.extern.slf4j.Slf4j;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Slf4j
class NodeMeasureListServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private MeasureListApprovalInfoUseCase measureListApprovalInfoUseCase;

    @InjectMocks
    private NodeMeasureListService nodeMeasureListService;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken("1", "N/A"));
    }

    @Test
    void getMeasures_resolvesMeasureOwnerName() {
        NodeMeasureListItemDto item = new NodeMeasureListItemDto();
        item.setId(1L);
        item.setTrackingId("M00001");
        item.setName("Measure A");
        item.setMeasureStatusCode("00");
        item.setMeasureOwnerId(10001L);
        item.setRegDtm(LocalDateTime.now());
        MeasureTaskBriefDto task = new MeasureTaskBriefDto();
        task.setAction("IN_PROGRESS");
        item.setTasks(List.of(task));

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any())).thenReturn(page);
        when(measureListApprovalInfoUseCase.getApprovalInfo(any())).thenReturn(List.of());

        User owner = new User();
        owner.setId(10001L);
        owner.setName("Tester");
        when(userQueryPort.findAllById(List.of(10001L))).thenReturn(List.of(owner));

        NodeMeasureListRequest request = new NodeMeasureListRequest();
        request.setPage(0);
        request.setSize(20);
        request.setBusinessId(1L);
        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request);
        log.info("NodeMeasureListServiceTest response: {}", result.getContent());

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getMeasureOwner()).isEqualTo("Tester");
        assertThat(result.getContent().get(0).getTasks()).isNotNull();
        assertThat(result.getContent().get(0).getTasks().getAction()).isEqualTo("IN_PROGRESS");
    }
}
