package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.List;
import java.util.Map;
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
    private MeasureSubmissionQueryPort measureSubmissionQueryPort;

    @InjectMocks
    private MySubmissionMeasureListService service;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMockedStatic;

    private static final Long BUSINESS_ID = 1L;
    private static final String STATUS_CODE = ComMeasureStatusCode.START.getCode();
    private static final String LEVEL_CODE = MeasureLevelCode.IL2.getCode();

    @BeforeEach
    void setUp() {
        contextInfoUtilMockedStatic = mockStatic(ContextInfoUtil.class);
    }

    @AfterEach
    void tearDown() {
        contextInfoUtilMockedStatic.close();
    }

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private NodeMeasure measureOf(Long id, String trackingId, String name, ComMeasureStatusCode status) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        m.setTrackingId(trackingId);
        m.setName(name);
        m.setMeasureStatusCode(status.getCode());
        return m;
    }

    private MeasureSubmission submissionOf(Long nodeMeasureId, String comment) {
        MeasureSubmission s = new MeasureSubmission();
        s.setNodeMeasureId(nodeMeasureId);
        s.setComment(comment);
        return s;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("현재 연월 기준 Submission이 있는 Measure는 isSubmitted=true + comment 반환, 없으면 false + null")
    void getMySubmissionMeasures_returnsCombinedSubmissionAndComment() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        NodeMeasure measure1 = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START);
        NodeMeasure measure2 = measureOf(20L, "M-0002", "Task B", ComMeasureStatusCode.COMPLETED);

        when(nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(mockUserId), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODE)))
                .thenReturn(List.of(measure1, measure2));

        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of(10L, submissionOf(10L, "2월 실적 반영 완료")));

        // when
        List<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(BUSINESS_ID);

        // then
        assertThat(result).hasSize(2);

        MySubmissionMeasureItemResponse res1 = result.get(0);
        assertThat(res1.getMeasureId()).isEqualTo(10L);
        assertThat(res1.getMeasureStatus()).isEqualTo("Started");
        assertThat(res1.getIsSubmitted()).isTrue();
        assertThat(res1.getComment()).isEqualTo("2월 실적 반영 완료");

        MySubmissionMeasureItemResponse res2 = result.get(1);
        assertThat(res2.getMeasureId()).isEqualTo(20L);
        assertThat(res2.getMeasureStatus()).isEqualTo("Completed");
        assertThat(res2.getIsSubmitted()).isFalse();
        assertThat(res2.getComment()).isNull();
    }

    @Test
    @DisplayName("Submission의 comment가 null이면 응답 comment도 null")
    void getMySubmissionMeasures_nullComment() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START);
        when(nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(mockUserId), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODE)))
                .thenReturn(List.of(measure));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of(10L, submissionOf(10L, null)));

        // when
        List<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(BUSINESS_ID);

        // then
        assertThat(result.get(0).getIsSubmitted()).isTrue();
        assertThat(result.get(0).getComment()).isNull();
    }

    @Test
    @DisplayName("Measure 목록이 비어있으면 Submission 조회 없이 빈 리스트를 반환한다")
    void getMySubmissionMeasures_emptyMeasures_returnsEmptyList() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);
        when(nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(mockUserId), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODE)))
                .thenReturn(List.of());

        // when
        List<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(BUSINESS_ID);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Measure 수와 관계없이 findCurrentMonthGroupedByNodeMeasureIds가 정확히 1번 호출된다 (N+1 없음)")
    void getMySubmissionMeasures_callsGroupedQueryOnce() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        when(nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(mockUserId), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODE)))
                .thenReturn(List.of(
                        measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START),
                        measureOf(20L, "M-0002", "Task B", ComMeasureStatusCode.START),
                        measureOf(30L, "M-0003", "Task C", ComMeasureStatusCode.START)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());

        // when
        service.getMySubmissionMeasures(BUSINESS_ID);

        // then - Measure가 3개여도 submission 쿼리는 1번
        verify(measureSubmissionQueryPort).findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("알 수 없는 상태 코드이면 CustomApiException이 발생한다")
    void getMySubmissionMeasures_throwsExceptionOnUnknownStatusCode() {
        // given
        Long mockUserId = 123L;
        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(mockUserId);

        NodeMeasure measure = new NodeMeasure();
        measure.setId(30L);
        measure.setTrackingId("M-0003");
        measure.setName("Task C");
        measure.setMeasureStatusCode("unknown_code");

        when(nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(mockUserId), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODE)))
                .thenReturn(List.of(measure));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());

        // when & then
        org.junit.jupiter.api.Assertions.assertThrows(com.lge.winx.shared.exception.CustomApiException.class, () -> {
            service.getMySubmissionMeasures(BUSINESS_ID);
        });
    }
}
