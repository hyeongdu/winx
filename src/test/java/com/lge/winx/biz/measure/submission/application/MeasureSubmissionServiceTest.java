package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.freezing.application.port.FreezingActiveCheckUseCase;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionTaskSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.request.SubmitMeasureRequest;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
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
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class MeasureSubmissionServiceTest {

    @InjectMocks
    private MeasureSubmissionService measureSubmissionService;

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;
    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    @Mock
    private MeasureLogQueryPort measureLogQueryPort;
    @Mock
    private MeasureSubmissionQueryPort measureSubmissionQueryPort;
    @Mock
    private MeasureSubmissionPotentialQueryPort measureSubmissionPotentialQueryPort;
    @Mock
    private MeasureSubmissionSavePort measureSubmissionSavePort;
    @Mock
    private MeasureSubmissionPotentialSavePort measureSubmissionPotentialSavePort;
    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock
    private MeasureHistoryLogSaveUseCase measureHistoryLogSaveUseCase;
    @Mock
    private FreezingActiveCheckUseCase freezingActiveCheckUseCase;
    @Mock
    private DeadlineSettingQueryPort deadlineSettingQueryPort;
    @Mock
    private UserBusinessRoleResolver userBusinessRoleResolver;
    @Mock
    private MeasureSubmissionTaskSavePort measureSubmissionTaskSavePort;
    @Mock
    private MeasureTaskQueryPort measureTaskQueryPort;

    private MockedStatic<AppClock> appClockMock;
    private MockedStatic<ContextInfoUtil> contextInfoUtilMock;

    /** 테스트에서 사용할 고정 현재 시각: 2026-03-12T10:00:00 */
    private static final LocalDateTime FIXED_NOW = LocalDateTime.of(2026, 3, 12, 10, 0, 0);
    private static final LocalDate FIXED_TODAY = FIXED_NOW.toLocalDate();

    @BeforeEach
    void setUpStaticMocks() {
        appClockMock = mockStatic(AppClock.class);
        appClockMock.when(AppClock::nowDateTime).thenReturn(FIXED_NOW);
        appClockMock.when(AppClock::today).thenReturn(FIXED_TODAY);

        contextInfoUtilMock = mockStatic(ContextInfoUtil.class);
        contextInfoUtilMock.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("tester01");
        contextInfoUtilMock.when(ContextInfoUtil::getContextMemberNoToLong).thenReturn(100L);

        // 기본 역할: PMO (기존 테스트가 권한 검증을 통과하도록)
        when(userBusinessRoleResolver.findRole(anyLong(), anyLong())).thenReturn(Optional.of(Role.PMO));
    }

    @AfterEach
    void tearDownStaticMocks() {
        appClockMock.close();
        contextInfoUtilMock.close();
    }

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private NodeMeasure nodeMeasureWith(Long id, Long businessId) {
        NodeMeasure nm = new NodeMeasure();
        nm.setId(id);
        nm.setNodeBusinessId(businessId);
        nm.setTrackingId("TRK-001");
        nm.setName("테스트 Measure");
        nm.setMeasureLevelCode("02"); // IL2
        nm.setMeasureStatusCode("00"); // START
        nm.setNodeInitiativeId(10L);
        nm.setIsActive(true);
        nm.setRegId("tester01");
        nm.setRegDtm(FIXED_NOW);
        nm.setCurrencyCode("KRW");
        return nm;
    }

    private MeasurePotential potentialWith(Long id, Long measureId, String accountCode) {
        MeasurePotential p = new MeasurePotential();
        p.setId(id);
        p.setNodeMeasureId(measureId);
        p.setMeasureAccountCode(accountCode);
        p.setMeasureAccountName("계정명-" + id);
        p.setTrackingId(id.intValue());
        p.setIsActive(true);
        return p;
    }

    private MeasurePotentialDetail detailWith(Long id, Long potentialId, Integer year, BigDecimal jan) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(id);
        d.setMeasurePotentialId(potentialId);
        d.setYear(year);
        d.setAmountJan(jan);
        d.setAmountFeb(BigDecimal.valueOf(200));
        d.setAmountMar(BigDecimal.ZERO);
        d.setAmountApr(BigDecimal.ZERO);
        d.setAmountMay(BigDecimal.ZERO);
        d.setAmountJun(BigDecimal.ZERO);
        d.setAmountJul(BigDecimal.ZERO);
        d.setAmountAug(BigDecimal.ZERO);
        d.setAmountSep(BigDecimal.ZERO);
        d.setAmountOct(BigDecimal.ZERO);
        d.setAmountNov(BigDecimal.ZERO);
        d.setAmountDec(BigDecimal.ZERO);
        return d;
    }

    /**
     * 마감일을 미래(FIXED_NOW 이후)로 설정하여 마감 전 상태를 만든다.
     * isMonthlyRepeat=false, 특정 날짜(2026-03-31 23:59) 사용.
     */
    private DeadlineSetting deadlineSettingBeforeDeadline() {
        DeadlineSetting ds = new DeadlineSetting();
        ds.setId(1L);
        ds.setNodeBusinessId(99L);
        ds.setYear(2026);
        ds.setMonth(3);
        ds.setDay(31);
        ds.setTime(LocalTime.of(23, 59));
        ds.setIsMonthlyRepeat(false);
        ds.setIsActive(true);
        ds.setRegId("admin");
        ds.setRegDtm(FIXED_NOW);
        return ds;
    }

    /**
     * 마감일을 과거(FIXED_NOW 이전)로 설정하여 마감 초과 상태를 만든다.
     * isMonthlyRepeat=false, 특정 날짜(2026-03-10 09:00) 사용.
     */
    private DeadlineSetting deadlineSettingAfterDeadline() {
        DeadlineSetting ds = new DeadlineSetting();
        ds.setId(2L);
        ds.setNodeBusinessId(99L);
        ds.setYear(2026);
        ds.setMonth(3);
        ds.setDay(10);
        ds.setTime(LocalTime.of(9, 0));
        ds.setIsMonthlyRepeat(false);
        ds.setIsActive(true);
        ds.setRegId("admin");
        ds.setRegDtm(FIXED_NOW);
        return ds;
    }

    private SubmitMeasureRequest requestWith(Long submissionId, LocalDateTime fetchedAt, String comment) {
        SubmitMeasureRequest req = new SubmitMeasureRequest();
        ReflectionTestUtils.setField(req, "submissionId", submissionId);
        ReflectionTestUtils.setField(req, "fetchedAt", fetchedAt);
        ReflectionTestUtils.setField(req, "comment", comment);
        return req;
    }

    /**
     * measureSubmissionSavePort.save()가 호출될 때 ID를 세팅하여 반환하도록 설정한다.
     */
    private void mockSubmissionSaveReturnsWithId(Long id) {
        when(measureSubmissionSavePort.save(any(MeasureSubmission.class))).thenAnswer(inv -> {
            MeasureSubmission s = inv.getArgument(0);
            s.setId(id);
            return s;
        });
    }

    /**
     * measureSubmissionPotentialSavePort.save()가 호출될 때 순차적으로 ID를 세팅하여 반환하도록 설정한다.
     */
    private void mockSubmissionPotentialSaveReturnsWithId(long startId) {
        AtomicLong counter = new AtomicLong(startId);
        when(measureSubmissionPotentialSavePort.save(any(MeasureSubmissionPotential.class))).thenAnswer(inv -> {
            MeasureSubmissionPotential sp = inv.getArgument(0);
            sp.setId(counter.getAndIncrement());
            return sp;
        });
    }

    // ── 정상 케이스 ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("TC-01: 신규 제출 성공 - potential 1개에 detail 2개(연도별)가 saveAllDetails에 size=2 리스트로 전달된다")
    void submit_newSubmission_oneToNDetailSnapshot_savesAllDetails() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        // potential 1개에 detail 2개 (2025년, 2026년)
        MeasurePotentialDetail detail2025 = detailWith(101L, 10L, 2025, BigDecimal.valueOf(100));
        MeasurePotentialDetail detail2026 = detailWith(102L, 10L, 2026, BigDecimal.valueOf(200));

        SubmitMeasureRequest request = requestWith(null, null, "신규 제출");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        mockSubmissionSaveReturnsWithId(100L);
        mockSubmissionPotentialSaveReturnsWithId(200L);
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of(detail2025, detail2026));

        // when
        measureSubmissionService.submit(measureId, request);

        // then: saveAllDetails가 1회 호출되고 size=2 리스트가 전달되어야 한다
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MeasureSubmissionPotentialDetail>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(measureSubmissionPotentialSavePort, times(1)).saveAllDetails(captor.capture());

        List<MeasureSubmissionPotentialDetail> savedDetails = captor.getValue();
        assertThat(savedDetails).hasSize(2);

        // 각 detail의 year가 올바르게 매핑되었는지 검증
        assertThat(savedDetails).extracting(MeasureSubmissionPotentialDetail::getYear)
                .containsExactlyInAnyOrder(2025, 2026);
    }

    @Test
    @DisplayName("TC-02: 신규 제출 성공 - potential 2개, 각각 detail 3개/1개 -> saveAllDetails 2회 호출, 첫 번째 size=3, 두 번째 size=1")
    void submit_newSubmission_multiplePotentials_saveAllDetailsCalledPerPotential() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        MeasurePotential potential1 = potentialWith(10L, measureId, "AC0001");
        MeasurePotential potential2 = potentialWith(20L, measureId, "AC0002");

        // potential1: detail 3개 (2024/2025/2026년)
        MeasurePotentialDetail p1d1 = detailWith(101L, 10L, 2024, BigDecimal.valueOf(100));
        MeasurePotentialDetail p1d2 = detailWith(102L, 10L, 2025, BigDecimal.valueOf(200));
        MeasurePotentialDetail p1d3 = detailWith(103L, 10L, 2026, BigDecimal.valueOf(300));

        // potential2: detail 1개 (2026년)
        MeasurePotentialDetail p2d1 = detailWith(201L, 20L, 2026, BigDecimal.valueOf(500));

        SubmitMeasureRequest request = requestWith(null, null, "멀티 potential 제출");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(potential1, potential2));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        mockSubmissionSaveReturnsWithId(100L);
        mockSubmissionPotentialSaveReturnsWithId(200L);

        // bulk 조회 시 potential1, potential2의 모든 detail 반환
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of(p1d1, p1d2, p1d3, p2d1));

        // when
        measureSubmissionService.submit(measureId, request);

        // then: saveAllDetails가 2회 호출되어야 한다
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MeasureSubmissionPotentialDetail>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(measureSubmissionPotentialSavePort, times(2)).saveAllDetails(captor.capture());

        List<List<MeasureSubmissionPotentialDetail>> allInvocations = captor.getAllValues();
        assertThat(allInvocations.get(0)).hasSize(3); // potential1: 3개
        assertThat(allInvocations.get(1)).hasSize(1); // potential2: 1개
    }

    @Test
    @DisplayName("TC-03: 재제출 성공 - 기존 SP/SPD 삭제 후 새 potential+detail 저장, 삭제 메서드 호출 검증")
    void submit_resubmission_deletesExistingAndSavesNew() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        Long existingSubmissionId = 50L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");
        MeasurePotentialDetail detail = detailWith(101L, 10L, 2026, BigDecimal.valueOf(300));

        // 기존 Submission이 존재
        MeasureSubmission existingSubmission = new MeasureSubmission();
        existingSubmission.setId(existingSubmissionId);
        existingSubmission.setNodeMeasureId(measureId);
        existingSubmission.setYear(2026);
        existingSubmission.setMonth(3);

        // 기존 SubmissionPotential 목록
        MeasureSubmissionPotential existingSp1 = new MeasureSubmissionPotential();
        existingSp1.setId(301L);
        existingSp1.setMeasureSubmissionId(existingSubmissionId);

        MeasureSubmissionPotential existingSp2 = new MeasureSubmissionPotential();
        existingSp2.setId(302L);
        existingSp2.setMeasureSubmissionId(existingSubmissionId);

        // 재제출 요청: submissionId 전달
        SubmitMeasureRequest request = requestWith(existingSubmissionId, null, "재제출");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.of(existingSubmission));
        when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(existingSubmissionId))
                .thenReturn(List.of(existingSp1, existingSp2));
        when(measureSubmissionSavePort.save(any(MeasureSubmission.class))).thenAnswer(inv -> inv.getArgument(0));
        mockSubmissionPotentialSaveReturnsWithId(400L);
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of(detail));

        // when
        measureSubmissionService.submit(measureId, request);

        // then: 기존 Detail 삭제 (sp1, sp2의 ID 목록으로 호출)
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> deleteDetailCaptor = ArgumentCaptor.forClass(List.class);
        verify(measureSubmissionPotentialSavePort)
                .deleteDetailsByMeasureSubmissionPotentialIdIn(deleteDetailCaptor.capture());
        assertThat(deleteDetailCaptor.getValue()).containsExactlyInAnyOrder(301L, 302L);

        // then: 기존 Potential 삭제
        verify(measureSubmissionPotentialSavePort)
                .deleteByMeasureSubmissionId(existingSubmissionId);

        // then: 새 detail 저장
        verify(measureSubmissionPotentialSavePort, times(1)).saveAllDetails(anyList());
    }

    // ── 예외 케이스 ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("TC-04: NodeMeasure가 존재하지 않으면 INVALID_REQUEST 예외 발생")
    void submit_nodeMeasureNotFound_throwsInvalidRequest() {
        // given
        Long measureId = 999L;
        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.empty());
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.INVALID_REQUEST));
    }

    @Test
    @DisplayName("TC-05-A: active Potential이 없으면 POTENTIAL_NOT_EXISTS 예외 발생")
    void submit_noPotentials_throwsPotentialNotExists() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.POTENTIAL_NOT_EXISTS));
    }

    @Test
    @DisplayName("TC-05-B: AC0000만 있는 경우 필터링 후 potential이 없으므로 POTENTIAL_NOT_EXISTS 예외 발생")
    void submit_onlyExcludedAccountCode_throwsPotentialNotExists() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        // AC0000만 있는 potential (필터링 대상)
        MeasurePotential excludedPotential = potentialWith(10L, measureId, "AC0000");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(excludedPotential));
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.POTENTIAL_NOT_EXISTS));
    }

    @Test
    @DisplayName("TC-06: Freezing 기간이면 SUBMISSION_FREEZING 예외 발생")
    void submit_freezingActive_throwsSubmissionFreezing() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(true);
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.SUBMISSION_FREEZING));
    }

    @Test
    @DisplayName("TC-07: 마감일이 초과되면 SUBMISSION_DEADLINE_EXCEEDED 예외 발생")
    void submit_deadlineExceeded_throwsSubmissionDeadlineExceeded() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        // FIXED_NOW(2026-03-12T10:00)보다 이전 마감일(2026-03-10T09:00) 설정
        DeadlineSetting expiredDeadline = deadlineSettingAfterDeadline();

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(expiredDeadline));
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.SUBMISSION_DEADLINE_EXCEEDED));
    }

    @Test
    @DisplayName("TC-08: fetchedAt 이후에 Potential/Detail 변경 로그가 있으면 SUBMISSION_TASK_POTENTIAL 예외 발생")
    void submit_staleData_throwsSubmissionTaskPotential() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        // fetchedAt을 FIXED_NOW보다 1시간 이전으로 설정
        LocalDateTime fetchedAt = FIXED_NOW.minusHours(1);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        // fetchedAt 이후에 변경 로그가 존재함을 mock
        when(measureLogQueryPort.existsByNodeMeasureIdAndTargetCodesAndRegDtmAfter(
                eq(measureId), anyList(), eq(fetchedAt))).thenReturn(true);

        SubmitMeasureRequest request = requestWith(null, fetchedAt, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.SUBMISSION_TASK_POTENTIAL));
    }

    @Test
    @DisplayName("TC-09: submissionId=null인데 기존 Submission이 있으면 SUBMISSION_EXSITS 예외 발생")
    void submit_duplicateSubmission_throwsSubmissionExists() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        // 이미 이번달 제출 내역이 존재
        MeasureSubmission existingSubmission = new MeasureSubmission();
        existingSubmission.setId(50L);
        existingSubmission.setNodeMeasureId(measureId);
        existingSubmission.setYear(2026);
        existingSubmission.setMonth(3);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.of(existingSubmission));

        // submissionId=null로 신규 제출 시도 (기존 있음)
        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.SUBMISSION_EXSITS));
    }

    @Test
    @DisplayName("TC-10: detail이 없는 potential은 saveAllDetails가 호출되지 않고 skip된다")
    void submit_potentialWithNoDetail_skipsSaveAllDetails() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        // potential은 있지만 detail이 없는 경우
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        SubmitMeasureRequest request = requestWith(null, null, "detail 없는 제출");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        mockSubmissionSaveReturnsWithId(100L);
        mockSubmissionPotentialSaveReturnsWithId(200L);

        // potential에 대한 detail이 없음 (빈 리스트 반환)
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of());

        // when
        measureSubmissionService.submit(measureId, request);

        // then: detail이 없으므로 saveAllDetails 미호출
        verify(measureSubmissionPotentialSavePort, never()).saveAllDetails(anyList());

        // 로그 저장은 정상 호출되어야 한다
        verify(measureHistoryLogSaveUseCase).saveSubmissionLog(any(NodeMeasure.class), anyLong(), eq("tester01"));
    }

    @Test
    @DisplayName("TC-11: 신규 제출 성공 시 Submission 로그가 저장된다")
    void submit_newSubmission_savesHistoryLog() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");
        MeasurePotentialDetail detail = detailWith(101L, 10L, 2026, BigDecimal.valueOf(100));

        SubmitMeasureRequest request = requestWith(null, null, "로그 검증용 제출");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        mockSubmissionSaveReturnsWithId(100L);
        mockSubmissionPotentialSaveReturnsWithId(200L);
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of(detail));

        // when
        measureSubmissionService.submit(measureId, request);

        // then: submissionId=100L, requesterId="tester01" 로 로그 저장 호출 검증
        verify(measureHistoryLogSaveUseCase).saveSubmissionLog(
                eq(nodeMeasure), eq(100L), eq("tester01"));
    }

    // ── 권한 검증 케이스 ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("TC-P01: 사업 내 역할이 없으면 ACCESS_DENIED 예외 발생")
    void validateSubmitPermission_noRole_throwsAccessDenied() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        Long userId = 100L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(userBusinessRoleResolver.findRole(userId, businessId)).thenReturn(Optional.empty());

        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.ACCESS_DENIED));
    }

    @Test
    @DisplayName("TC-P02: PMO/ADMIN이 아닌 역할이라도 userId가 measureOwnerId와 일치하면 권한 통과 (POTENTIAL_NOT_EXISTS 단계까지 진행)")
    void validateSubmitPermission_anyRoleMatchingUserId_passesPermission() {
        // given: BOARD_COACH 역할 — PMO/ADMIN이 아닌 역할로 userId == measureOwnerId 조건만으로 통과함을 검증
        Long measureId = 1L;
        Long businessId = 99L;
        Long userId = 100L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        nodeMeasure.setMeasureOwnerId(userId); // userId와 동일한 ownerId

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(userBusinessRoleResolver.findRole(userId, businessId)).thenReturn(Optional.of(Role.BOARD_COACH));
        // potential 없음 — 권한 통과 후 다음 단계 검증 목적
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());

        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then: 권한 체크를 통과하고 POTENTIAL_NOT_EXISTS 단계에서 실패해야 함
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.POTENTIAL_NOT_EXISTS));
    }

    @Test
    @DisplayName("TC-P03: PMO/ADMIN이 아닌 역할이고 userId가 measureOwnerId와 다르면 ACCESS_DENIED 예외 발생")
    void validateSubmitPermission_anyRoleDifferentUserId_throwsAccessDenied() {
        // given: BOARD_COACH 역할 — PMO/ADMIN이 아니며 userId != measureOwnerId → ACCESS_DENIED
        Long measureId = 1L;
        Long businessId = 99L;
        Long userId = 100L;
        Long anotherOwnerId = 999L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        nodeMeasure.setMeasureOwnerId(anotherOwnerId); // userId와 다른 ownerId

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(userBusinessRoleResolver.findRole(userId, businessId)).thenReturn(Optional.of(Role.BOARD_COACH));

        SubmitMeasureRequest request = requestWith(null, null, null);

        // when & then
        assertThatThrownBy(() -> measureSubmissionService.submit(measureId, request))
                .isInstanceOf(CustomApiException.class)
                .satisfies(ex -> assertThat(((CustomApiException) ex).getErrorCode())
                        .isEqualTo(BaseErrorCode.ACCESS_DENIED));
    }

    @Test
    @DisplayName("TC-12: detail의 null 금액 필드는 0으로 처리되어 totalAmount가 올바르게 계산된다")
    void submit_nullAmountFields_treatedAsZeroInTotal() {
        // given
        Long measureId = 1L;
        Long businessId = 99L;
        NodeMeasure nodeMeasure = nodeMeasureWith(measureId, businessId);
        MeasurePotential potential = potentialWith(10L, measureId, "AC0001");

        // amountJan만 설정하고 나머지는 null
        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setId(101L);
        detail.setMeasurePotentialId(10L);
        detail.setYear(2026);
        detail.setAmountJan(BigDecimal.valueOf(1000));
        // 나머지 12개월 필드 null (생략)

        SubmitMeasureRequest request = requestWith(null, null, "null 금액 테스트");

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(nodeMeasure));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
        when(freezingActiveCheckUseCase.isFreezingActive(businessId)).thenReturn(false);
        when(deadlineSettingQueryPort.findActiveByBusinessId(businessId))
                .thenReturn(Optional.of(deadlineSettingBeforeDeadline()));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(eq(measureId), anyInt(), anyInt()))
                .thenReturn(Optional.empty());
        mockSubmissionSaveReturnsWithId(100L);
        mockSubmissionPotentialSaveReturnsWithId(200L);
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                .thenReturn(List.of(detail));

        // when
        measureSubmissionService.submit(measureId, request);

        // then: saveAllDetails 호출되고, totalAmount = 1000 (amountJan) + 0 * 11 = 1000
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<MeasureSubmissionPotentialDetail>> captor =
                ArgumentCaptor.forClass(List.class);
        verify(measureSubmissionPotentialSavePort, times(1)).saveAllDetails(captor.capture());

        MeasureSubmissionPotentialDetail saved = captor.getValue().get(0);
        assertThat(saved.getAmountJan()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(saved.getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(1000));
    }
}
