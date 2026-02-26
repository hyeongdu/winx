package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MySubmissionMeasureListServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MySubmissionMeasureQueryPort submissionQueryPort;

    @InjectMocks
    private MySubmissionMeasureListService service;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMockedStatic;

    @BeforeEach
    void setUp() {
        contextInfoUtilMockedStatic = mockStatic(ContextInfoUtil.class);
    }

    @AfterEach
    void tearDown() {
        contextInfoUtilMockedStatic.close();
    }

    @Test
    @DisplayName("나의 Measure List 정상 조회 테스트 - 도메인 분리 로직 확인")
    void getMySubmissionMeasures() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        NodeMeasure measure1 = new NodeMeasure();
        measure1.setId(10L);
        measure1.setTrackingId("M-0001");
        measure1.setName("Task A");
        measure1.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());

        NodeMeasure measure2 = new NodeMeasure();
        measure2.setId(20L);
        measure2.setTrackingId("M-0002");
        measure2.setName("Task B");
        measure2.setMeasureStatusCode(ComMeasureStatusCode.COMPLETED.getCode());

        // NodeMeasure 목록 반환 (2건)
        when(nodeMeasureQueryPort.findByMeasureOwnerId(eq(mockUserId)))
                .thenReturn(List.of(measure1, measure2));

        // 제출 여부 필터링 반환 (1번만 제출됨)
        when(submissionQueryPort.findSubmittedMeasureIds(anyList())).thenReturn(Set.of(10L));

        // when
        List<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures();

        // then
        assertThat(result).hasSize(2);

        MySubmissionMeasureItemResponse res1 = result.get(0);
        assertThat(res1.getMeasureId()).isEqualTo(10L);
        assertThat(res1.getTrackingId()).isEqualTo("M-0001");
        assertThat(res1.getMeasureStatus()).isEqualTo("Start"); // 00 -> Start
        assertThat(res1.getIsSubmitted()).isTrue();

        MySubmissionMeasureItemResponse res2 = result.get(1);
        assertThat(res2.getMeasureId()).isEqualTo(20L);
        assertThat(res2.getTrackingId()).isEqualTo("M-0002");
        assertThat(res2.getMeasureStatus()).isEqualTo("Completed"); // 01 -> Completed
        assertThat(res2.getIsSubmitted()).isFalse();
    }

    @Test
    @DisplayName("나의 Measure List 예외 테스트 - 알 수 없는 상태 코드")
    void getMySubmissionMeasures_ThrowsExceptionOnUnknownErrorCode() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        NodeMeasure measure = new NodeMeasure();
        measure.setId(30L);
        measure.setTrackingId("M-0003");
        measure.setName("Task C");
        measure.setMeasureStatusCode("unknown_code"); // 유효하지 않은 코드

        when(nodeMeasureQueryPort.findByMeasureOwnerId(eq(mockUserId)))
                .thenReturn(List.of(measure));
        when(submissionQueryPort.findSubmittedMeasureIds(anyList())).thenReturn(Set.of(30L));

        // when & then
        org.junit.jupiter.api.Assertions.assertThrows(com.lge.winx.shared.exception.CustomApiException.class, () -> {
            service.getMySubmissionMeasures();
        });
    }
}
