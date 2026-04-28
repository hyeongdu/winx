package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.request.MySubmissionMeasureListRequest;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class MySubmissionMeasureListServiceTest {

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasureSubmissionQueryPort measureSubmissionQueryPort;

    @Mock
    private DeadlineSettingQueryPort deadlineSettingQueryPort;

    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private MySubmissionMeasureListService service;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMockedStatic;
    private MockedStatic<AppClock> appClockMockedStatic;

    private static final Long BUSINESS_ID = 1L;
    private static final Long MOCK_USER_ID = 123L;
    private static final String STATUS_CODE = ComMeasureStatusCode.START.getCode();
    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL2.getCode(), MeasureLevelCode.IL3.getCode(), MeasureLevelCode.IL4.getCode());

    // 테스트 기준 날짜: 2026-03-12 10:00
    private static final LocalDate FAKE_TODAY = LocalDate.of(2026, 3, 12);
    private static final LocalDateTime FAKE_NOW = LocalDateTime.of(2026, 3, 12, 10, 0);

    @BeforeEach
    void setUp() {
        contextInfoUtilMockedStatic = mockStatic(ContextInfoUtil.class);
        appClockMockedStatic = mockStatic(AppClock.class);

        contextInfoUtilMockedStatic.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(MOCK_USER_ID);
        appClockMockedStatic.when(AppClock::today).thenReturn(FAKE_TODAY);
        appClockMockedStatic.when(AppClock::nowDateTime).thenReturn(FAKE_NOW);
    }

    @AfterEach
    void tearDown() {
        appClockMockedStatic.close();
        contextInfoUtilMockedStatic.close();
    }

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private MySubmissionMeasureListRequest requestOf(Long businessId, String search) {
        MySubmissionMeasureListRequest request = new MySubmissionMeasureListRequest();
        request.setBusinessId(businessId);
        request.setSearch(search);
        return request;
    }

    private NodeMeasure measureOf(Long id, String trackingId, String name,
            ComMeasureStatusCode status, MeasureLevelCode level) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        m.setTrackingId(trackingId);
        m.setName(name);
        m.setMeasureStatusCode(status.getCode());
        m.setMeasureLevelCode(level.getCode());
        return m;
    }

    private MeasureSubmission submissionOf(Long nodeMeasureId, String comment) {
        MeasureSubmission s = new MeasureSubmission();
        s.setNodeMeasureId(nodeMeasureId);
        s.setComment(comment);
        return s;
    }

    private DeadlineSetting settingOf(int day, LocalTime time, boolean isMonthlyRepeat) {
        DeadlineSetting s = new DeadlineSetting();
        s.setDay(day);
        s.setTime(time);
        s.setIsMonthlyRepeat(isMonthlyRepeat);
        return s;
    }

    // ── 기존 테스트 케이스 ──────────────────────────────────────────────────────

    @Test
    @DisplayName("현재 연월 기준 Submission이 있는 Measure는 isSubmitted=true + comment 반환, 없으면 false + null")
    void getMySubmissionMeasures_returnsCombinedSubmissionAndComment() {
        // given
        NodeMeasure measure1 = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);
        NodeMeasure measure2 = measureOf(20L, "M-0002", "Task B", ComMeasureStatusCode.COMPLETED, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure1, measure2)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of(10L, submissionOf(10L, "2월 실적 반영 완료")));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result.getContent()).hasSize(2);

        MySubmissionMeasureItemResponse res1 = result.getContent().get(0);
        assertThat(res1.getMeasureId()).isEqualTo(10L);
        assertThat(res1.getMeasureStatus()).isEqualTo("Started");
        assertThat(res1.getIsSubmitted()).isTrue();
        assertThat(res1.getComment()).isEqualTo("2월 실적 반영 완료");

        MySubmissionMeasureItemResponse res2 = result.getContent().get(1);
        assertThat(res2.getMeasureId()).isEqualTo(20L);
        assertThat(res2.getMeasureStatus()).isEqualTo("Completed");
        assertThat(res2.getIsSubmitted()).isFalse();
        assertThat(res2.getComment()).isNull();
    }

    @Test
    @DisplayName("Submission의 comment가 null이면 응답 comment도 null")
    void getMySubmissionMeasures_nullComment() {
        // given
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of(10L, submissionOf(10L, null)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result.getContent().get(0).getIsSubmitted()).isTrue();
        assertThat(result.getContent().get(0).getComment()).isNull();
    }

    @Test
    @DisplayName("Measure 목록이 비어있으면 Submission 조회 없이 빈 페이지를 반환한다")
    void getMySubmissionMeasures_emptyMeasures_returnsEmptyPage() {
        // given
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result.getContent()).isEmpty();
    }

    @Test
    @DisplayName("사업에 역할이 없으면 포트 조회 없이 빈 페이지를 반환한다")
    void getMySubmissionMeasures_noRole_returnsEmptyPage() {
        // given
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result).isEqualTo(Page.empty());
    }

    @Test
    @DisplayName("PMO 역할이면 전체 Measure 페이지 조회 포트를 사용한다")
    void getMySubmissionMeasures_pmoRole_usesBusinessLevelQuery() {
        // given
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.PMO));
        when(nodeMeasureQueryPort.findPageByBusinessIdAndStatusAndLevel(
                eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result.getContent()).hasSize(1);
        verify(nodeMeasureQueryPort).findPageByBusinessIdAndStatusAndLevel(
                eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class));
    }

    @Test
    @DisplayName("Measure 수와 관계없이 findCurrentMonthGroupedByNodeMeasureIds가 정확히 1번 호출된다 (N+1 없음)")
    void getMySubmissionMeasures_callsGroupedQueryOnce() {
        // given
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(
                        measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2),
                        measureOf(20L, "M-0002", "Task B", ComMeasureStatusCode.START, MeasureLevelCode.IL2),
                        measureOf(30L, "M-0003", "Task C", ComMeasureStatusCode.START, MeasureLevelCode.IL2))));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then - Measure가 3개여도 submission 쿼리는 1번
        verify(measureSubmissionQueryPort).findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("알 수 없는 상태 코드이면 CustomApiException이 발생한다")
    void getMySubmissionMeasures_throwsExceptionOnUnknownStatusCode() {
        // given
        NodeMeasure measure = new NodeMeasure();
        measure.setId(30L);
        measure.setTrackingId("M-0003");
        measure.setName("Task C");
        measure.setMeasureStatusCode("unknown_code");
        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when & then
        org.junit.jupiter.api.Assertions.assertThrows(com.lge.winx.shared.exception.CustomApiException.class, () -> {
            service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));
        });
    }

    // ── deadline / canSubmit 관련 테스트 케이스 ────────────────────────────────

    @Test
    @DisplayName("deadlineSetting이 없으면 deadline은 현재 월의 마지막 날이고, canSubmit은 false이다")
    void getMySubmissionMeasures_noDeadlineSetting_deadlineIsLastDayAndCanSubmitFalse() {
        // given - FAKE_TODAY = 2026-03-12, 3월 마지막 날 = 31일
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        MySubmissionMeasureItemResponse response = result.getContent().get(0);
        assertThat(response.getDeadline()).isEqualTo(LocalDate.of(2026, 3, 31));
        // setting이 null이면 MeasureSubmitPolicy.canSubmit은 항상 false
        assertThat(response.getCanSubmit()).isFalse();
    }

    @Test
    @DisplayName("deadlineSetting 있고 isMonthlyRepeat=true이며 마감 전이면 canSubmit=true이다")
    void getMySubmissionMeasures_withDeadlineSetting_monthlyRepeat_beforeDeadline_canSubmitTrue() {
        // given
        // 마감 설정: 매월 25일 18:00
        // FAKE_TODAY = 2026-03-12, FAKE_NOW = 2026-03-12 10:00 → 마감(2026-03-25 18:00) 전
        DeadlineSetting setting = settingOf(25, LocalTime.of(18, 0), true);
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.of(setting));

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        MySubmissionMeasureItemResponse response = result.getContent().get(0);
        assertThat(response.getDeadline()).isEqualTo(LocalDateTime.of(2026, 3, 25, 18, 0));
        assertThat(response.getCanSubmit()).isTrue();
    }

    @Test
    @DisplayName("deadlineSetting 있고 마감 이후이면 canSubmit=false이다")
    void getMySubmissionMeasures_withDeadlineSetting_afterDeadline_canSubmitFalse() {
        // given
        // 마감 설정: 매월 10일 18:00
        // FAKE_TODAY = 2026-03-12, FAKE_NOW = 2026-03-12 10:00 → 마감(2026-03-10 18:00) 이후
        DeadlineSetting setting = settingOf(10, LocalTime.of(18, 0), true);
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.of(setting));

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        MySubmissionMeasureItemResponse response = result.getContent().get(0);
        assertThat(response.getDeadline()).isEqualTo(LocalDateTime.of(2026, 3, 10, 18, 0));
        assertThat(response.getCanSubmit()).isFalse();
    }

    @Test
    @DisplayName("search 파라미터가 있으면 nodeMeasureQueryPort에 search 값을 전달한다")
    void getMySubmissionMeasures_withSearch_passesSearchToPort() {
        // given
        String search = "Task";
        NodeMeasure measure = measureOf(10L, "M-0001", "Task A", ComMeasureStatusCode.START, MeasureLevelCode.IL2);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), eq(search), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, search));

        // then
        assertThat(result.getContent()).hasSize(1);
        verify(nodeMeasureQueryPort).findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), eq(search), any(Pageable.class));
    }

    @Test
    @DisplayName("IL1 레벨 Measure는 deadlineSetting이 있어도 canSubmit=false이다")
    void getMySubmissionMeasures_il1Level_canSubmitFalse() {
        // given - IL1은 IL2 미만이므로 MeasureSubmitPolicy에서 false 반환
        DeadlineSetting setting = settingOf(25, LocalTime.of(18, 0), true);

        NodeMeasure measure = new NodeMeasure();
        measure.setId(10L);
        measure.setTrackingId("M-0001");
        measure.setName("Task A");
        measure.setMeasureStatusCode(ComMeasureStatusCode.START.getCode());
        measure.setMeasureLevelCode(MeasureLevelCode.IL1.getCode());

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(nodeMeasureQueryPort.findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(measure)));
        when(measureSubmissionQueryPort.findCurrentMonthGroupedByNodeMeasureIds(anyList(), anyInt(), anyInt()))
                .thenReturn(Map.of());
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.of(setting));

        // when
        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // then
        assertThat(result.getContent().get(0).getCanSubmit()).isFalse();
    }
}
