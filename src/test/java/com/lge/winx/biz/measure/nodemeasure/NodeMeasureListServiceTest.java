package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureListService;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import java.util.List;
import java.util.Optional;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureListServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private UserQueryPort userQueryPort;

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
        item.setMeasureOwnerId(10001L);

        Page<NodeMeasureListItemDto> page = new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1);
        when(nodeMeasureQueryPort.findAll(any(), any())).thenReturn(page);

        User owner = new User();
        owner.setId(10001L);
        owner.setName("Tester");
        when(userQueryPort.findById(10001L)).thenReturn(Optional.of(owner));

        NodeMeasureListRequest request = new NodeMeasureListRequest();
        Page<NodeMeasureListResponse> result = nodeMeasureListService.getMeasures(request);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getMeasureOwner()).isEqualTo("Tester");
    }
}
