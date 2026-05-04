package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.request.MySubmissionMeasureListRequest;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.persistence.dto.MySubmissionMeasureDto;
import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class MySubmissionMeasureListServiceTest {

    @Mock private MySubmissionMeasureQueryPort mySubmissionMeasureQueryPort;
    @Mock private DeadlineSettingQueryPort deadlineSettingQueryPort;
    @Mock private UserBusinessRoleResolver userBusinessRoleResolver;

    @InjectMocks
    private MySubmissionMeasureListService service;

    private MockedStatic<ContextInfoUtil> contextInfoUtilMock;
    private MockedStatic<AppClock> appClockMock;

    private static final Long BUSINESS_ID = 1L;
    private static final Long MOCK_USER_ID = 123L;
    private static final String STATUS_CODE = ComMeasureStatusCode.START.getCode();
    private static final List<String> LEVEL_CODES = List.of(
            MeasureLevelCode.IL2.getCode(), MeasureLevelCode.IL3.getCode(), MeasureLevelCode.IL4.getCode());

    // 테스트 기준 날짜: 2026-03-12 10:00
    private static final LocalDate FAKE_TODAY = LocalDate.of(2026, 3, 12);
    private static final LocalDateTime FAKE_NOW = LocalDateTime.of(2026, 3, 12, 10, 0);
    private static final int FAKE_YEAR = 2026;
    private static final int FAKE_MONTH = 3;

    @BeforeEach
    void setUp() {
        contextInfoUtilMock = mockStatic(ContextInfoUtil.class);
        appClockMock = mockStatic(AppClock.class);
        contextInfoUtilMock.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(MOCK_USER_ID);
        appClockMock.when(AppClock::today).thenReturn(FAKE_TODAY);
        appClockMock.when(AppClock::nowDateTime).thenReturn(FAKE_NOW);
    }

    @AfterEach
    void tearDown() {
        appClockMock.close();
        contextInfoUtilMock.close();
    }

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private MySubmissionMeasureListRequest requestOf(Long businessId, String search) {
        MySubmissionMeasureListRequest req = new MySubmissionMeasureListRequest();
        req.setBusinessId(businessId);
        req.setSearch(search);
        return req;
    }

    private MySubmissionMeasureListRequest requestOf(Long businessId, String search, Integer year) {
        MySubmissionMeasureListRequest req = requestOf(businessId, search);
        req.setYear(year);
        return req;
    }

    private MySubmissionMeasureDto dto(Long id, String trackingId,
            ComMeasureStatusCode status, MeasureLevelCode level,
            Boolean isSubmitted, String comment) {
        return dto(id, trackingId, status, level, isSubmitted, comment, false);
    }

    private MySubmissionMeasureDto dto(Long id, String trackingId,
            ComMeasureStatusCode status, MeasureLevelCode level,
            Boolean isSubmitted, String comment, boolean secure) {
        return new MySubmissionMeasureDto(id, trackingId, "Measure " + id,
                status.getCode(), level.getCode(), secure, isSubmitted,
                isSubmitted ? id * 100 : null, comment);
    }

    private DeadlineSetting settingOf(int day, LocalTime time, boolean isMonthlyRepeat) {
        DeadlineSetting s = new DeadlineSetting();
        s.setDay(day);
        s.setTime(time);
        s.setIsMonthlyRepeat(isMonthlyRepeat);
        return s;
    }

    // ── 기본 동작 ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("MEASURE_OWNER 역할이면 owner 기준 포트를 사용하고 isSubmitted, comment가 응답에 반환된다")
    void getMySubmissionMeasures_measureOwnerRole_usesOwnerQuery() {
        MySubmissionMeasureDto submitted = dto(10L, "M-0001", ComMeasureStatusCode.START, MeasureLevelCode.IL2, true, "완료", true);
        MySubmissionMeasureDto notSubmitted = dto(20L, "M-0002", ComMeasureStatusCode.START, MeasureLevelCode.IL2, false, null);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                eq(MOCK_USER_ID), eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES),
                isNull(), eq(FAKE_YEAR), eq(FAKE_MONTH), isNull(), anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(submitted, notSubmitted)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().get(0).getIsSubmitted()).isTrue();
        assertThat(result.getContent().get(0).getComment()).isEqualTo("완료");
        assertThat(result.getContent().get(0).isSecure()).isTrue();
        assertThat(result.getContent().get(1).getIsSubmitted()).isFalse();
        assertThat(result.getContent().get(1).getComment()).isNull();
        assertThat(result.getContent().get(1).isSecure()).isFalse();
    }

    @Test
    @DisplayName("PMO 역할이면 business 전체 포트를 사용한다")
    void getMySubmissionMeasures_pmoRole_usesBusinessQuery() {
        MySubmissionMeasureDto dto = dto(10L, "M-0001", ComMeasureStatusCode.START, MeasureLevelCode.IL2, false, null);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.PMO));
        when(mySubmissionMeasureQueryPort.findPageByBusinessOrderBySubmission(
                eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES),
                isNull(), eq(FAKE_YEAR), eq(FAKE_MONTH), isNull(), anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(dto)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        assertThat(result.getContent()).hasSize(1);
        verify(mySubmissionMeasureQueryPort).findPageByBusinessOrderBySubmission(
                eq(BUSINESS_ID), eq(STATUS_CODE), eq(LEVEL_CODES),
                isNull(), eq(FAKE_YEAR), eq(FAKE_MONTH), isNull(), anyString(), any(Pageable.class));
    }

    @Test
    @DisplayName("역할이 없으면 포트 조회 없이 빈 페이지를 반환한다")
    void getMySubmissionMeasures_noRole_returnsEmptyPage() {
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.empty());

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        assertThat(result).isEqualTo(Page.empty());
    }

    // ── year 필터 전달 ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("request.year가 있으면 yearFilter에 해당 값이 포트로 전달된다")
    void getMySubmissionMeasures_withYear_passesYearFilterToPort() {
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), eq(2025), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null, 2025));

        verify(mySubmissionMeasureQueryPort).findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), eq(2025), any(), any());
    }

    @Test
    @DisplayName("request.year가 null이면 yearFilter=null이 포트로 전달된다")
    void getMySubmissionMeasures_withoutYear_passesNullYearFilterToPort() {
        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), isNull(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null, null));

        verify(mySubmissionMeasureQueryPort).findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), isNull(), any(), any());
    }

    @Test
    @DisplayName("submission JOIN용 year는 AppClock 기준이고, yearFilter는 request.year 기준이다")
    void getMySubmissionMeasures_submissionYearUsesAppClock_yearFilterUsesRequest() {
        ArgumentCaptor<Integer> submissionYearCaptor = ArgumentCaptor.forClass(Integer.class);
        ArgumentCaptor<Integer> yearFilterCaptor = ArgumentCaptor.forClass(Integer.class);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(),
                submissionYearCaptor.capture(), anyInt(),
                yearFilterCaptor.capture(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null, 2023));

        assertThat(submissionYearCaptor.getValue()).isEqualTo(FAKE_YEAR); // AppClock 기준
        assertThat(yearFilterCaptor.getValue()).isEqualTo(2023);          // request 기준
    }

    // ── deadline / canSubmit ──────────────────────────────────────────────────

    @Test
    @DisplayName("deadlineSetting이 없으면 deadline은 당월 마지막 날 23:59:59이고 canSubmit은 false이다")
    void getMySubmissionMeasures_noDeadlineSetting_deadlineIsLastDayOfMonth() {
        MySubmissionMeasureDto dto = dto(10L, "M-0001", ComMeasureStatusCode.START, MeasureLevelCode.IL2, false, null);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(dto)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.empty());

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        // FAKE_TODAY = 2026-03-12, 3월 마지막 날 = 31일 23:59:59
        assertThat(result.getContent().get(0).getDeadline()).isEqualTo(LocalDateTime.of(2026, 3, 31, 23, 59, 59));
        assertThat(result.getContent().get(0).getCanSubmit()).isFalse();
    }

    @Test
    @DisplayName("마감일 전이면 canSubmit=true이다")
    void getMySubmissionMeasures_beforeDeadline_canSubmitTrue() {
        // FAKE_TODAY = 2026-03-12, FAKE_NOW = 2026-03-12 10:00 → 마감(2026-03-25 18:00) 전
        DeadlineSetting setting = settingOf(25, LocalTime.of(18, 0), true);
        MySubmissionMeasureDto dto = dto(10L, "M-0001", ComMeasureStatusCode.START, MeasureLevelCode.IL2, false, null);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(dto)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.of(setting));

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        assertThat(result.getContent().get(0).getDeadline()).isEqualTo(LocalDateTime.of(2026, 3, 25, 18, 0));
        assertThat(result.getContent().get(0).getCanSubmit()).isTrue();
    }

    @Test
    @DisplayName("마감일 이후이면 canSubmit=false이다")
    void getMySubmissionMeasures_afterDeadline_canSubmitFalse() {
        // FAKE_TODAY = 2026-03-12, FAKE_NOW = 2026-03-12 10:00 → 마감(2026-03-10 18:00) 이후
        DeadlineSetting setting = settingOf(10, LocalTime.of(18, 0), true);
        MySubmissionMeasureDto dto = dto(10L, "M-0001", ComMeasureStatusCode.START, MeasureLevelCode.IL2, false, null);

        when(userBusinessRoleResolver.findRole(MOCK_USER_ID, BUSINESS_ID)).thenReturn(Optional.of(Role.MEASURE_OWNER));
        when(mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                any(), any(), any(), any(), any(), anyInt(), anyInt(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(dto)));
        when(deadlineSettingQueryPort.findActiveByBusinessId(BUSINESS_ID)).thenReturn(Optional.of(setting));

        Page<MySubmissionMeasureItemResponse> result = service.getMySubmissionMeasures(requestOf(BUSINESS_ID, null));

        assertThat(result.getContent().get(0).getDeadline()).isEqualTo(LocalDateTime.of(2026, 3, 10, 18, 0));
        assertThat(result.getContent().get(0).getCanSubmit()).isFalse();
    }
}
