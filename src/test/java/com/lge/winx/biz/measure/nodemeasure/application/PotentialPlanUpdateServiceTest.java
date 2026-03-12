package com.lge.winx.biz.measure.nodemeasure.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PotentialPlanUpdateServiceTest {

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasurePotentialCommandPort measurePotentialCommandPort;

    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

    @Mock
    private MeasurePotentialDetailRepository measurePotentialDetailRepository;

    @Mock
    private PotentialDataConvertWithFx potentialDataConvertWithFx;

    @InjectMocks
    private PotentialPlanUpdateService potentialPlanUpdateService;

    @Captor
    private ArgumentCaptor<List<MeasurePotentialDetail>> detailListCaptor;

    @Captor
    private ArgumentCaptor<MeasurePotential> potentialCaptor;

    private MockedStatic<ContextInfoUtil> mockContextInfoUtil;
    private MockedStatic<AppClock> mockAppClock;
    private LocalDateTime mockNow;

    @BeforeEach
    void setUp() {
        mockContextInfoUtil = mockStatic(ContextInfoUtil.class);
        mockContextInfoUtil.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("user1");

        mockNow = LocalDateTime.of(2026, 1, 1, 12, 0);
        mockAppClock = mockStatic(AppClock.class);
        mockAppClock.when(AppClock::nowDateTime).thenReturn(mockNow);
    }

    @AfterEach
    void tearDown() {
        mockContextInfoUtil.close();
        mockAppClock.close();
    }

    // ──────────────────────────────────────────────
    // null / empty 입력 처리
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("command가 null이면 아무 작업도 하지 않는다")
    void updatePotentialPlan_nullCommand_returnsEarly() {
        potentialPlanUpdateService.updatePotentialPlan(null);

        verifyNoInteractions(measurePotentialQueryPort, measurePotentialCommandPort,
                measurePotentialDetailQueryPort, measurePotentialDetailRepository,
                potentialDataConvertWithFx);
    }

    @Test
    @DisplayName("measureId가 null이면 아무 작업도 하지 않는다")
    void updatePotentialPlan_nullMeasureId_returnsEarly() {
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(null);

        potentialPlanUpdateService.updatePotentialPlan(command);

        verifyNoInteractions(measurePotentialQueryPort, measurePotentialCommandPort,
                measurePotentialDetailQueryPort, measurePotentialDetailRepository,
                potentialDataConvertWithFx);
    }

    // ──────────────────────────────────────────────
    // 통화 변경 (applyCurrencyChange)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("from/to 통화가 다르면 기존 Detail에 환율 변환을 적용하고 saveAll 한다")
    void updatePotentialPlan_currencyChange_appliesConversionAndSavesAll() {
        // given
        Long measureId = 1L;
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);
        command.setFromCurrencyCode("USD");
        command.setToCurrencyCode("KRW");

        MeasurePotential potential = new MeasurePotential();
        potential.setId(10L);
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(potential));

        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setId(100L);
        detail.setMeasurePotentialId(10L);
        detail.setYear(2026);
        detail.setAmountJan(BigDecimal.valueOf(100));
        detail.setTotalAmount(BigDecimal.valueOf(100));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                .thenReturn(List.of(detail));

        PotentialDetailAmounts converted = PotentialDetailAmounts.builder()
                .id(100L)
                .year(2026)
                .amountJan(BigDecimal.valueOf(130000))
                .totalAmount(BigDecimal.valueOf(130000))
                .build();
        when(potentialDataConvertWithFx.convertList(anyList(), eq(0L), eq("USD"), eq("KRW")))
                .thenReturn(List.of(converted));

        // when
        potentialPlanUpdateService.updatePotentialPlan(command);

        // then
        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        List<MeasurePotentialDetail> savedDetails = detailListCaptor.getValue();
        assertEquals(1, savedDetails.size());

        MeasurePotentialDetail savedDetail = savedDetails.get(0);
        assertEquals(BigDecimal.valueOf(130000), savedDetail.getAmountJan());
        assertEquals(BigDecimal.valueOf(130000), savedDetail.getTotalAmount());
        assertEquals("user1", savedDetail.getUpdId());
        assertEquals(mockNow, savedDetail.getUpdDtm());
    }

    @Test
    @DisplayName("from/to 통화가 같으면 통화 변환을 수행하지 않는다")
    void updatePotentialPlan_sameCurrency_skipsCurrencyChange() {
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(1L);
        command.setFromCurrencyCode("USD");
        command.setToCurrencyCode("USD");

        potentialPlanUpdateService.updatePotentialPlan(command);

        verify(measurePotentialQueryPort, never()).findActiveByNodeMeasureId(anyLong());
        verifyNoInteractions(potentialDataConvertWithFx);
    }

    @Test
    @DisplayName("통화 변경 시 MeasurePotential이 없으면 변환을 건너뛴다")
    void updatePotentialPlan_currencyChange_noPotentials_skips() {
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(1L);
        command.setFromCurrencyCode("USD");
        command.setToCurrencyCode("KRW");

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L))
                .thenReturn(Collections.emptyList());

        potentialPlanUpdateService.updatePotentialPlan(command);

        verifyNoInteractions(potentialDataConvertWithFx);
        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("통화 변경 시 MeasurePotentialDetail이 없으면 변환을 건너뛴다")
    void updatePotentialPlan_currencyChange_noDetails_skips() {
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(1L);
        command.setFromCurrencyCode("USD");
        command.setToCurrencyCode("KRW");

        MeasurePotential potential = new MeasurePotential();
        potential.setId(10L);
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L))
                .thenReturn(List.of(potential));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                .thenReturn(Collections.emptyList());

        potentialPlanUpdateService.updatePotentialPlan(command);

        verifyNoInteractions(potentialDataConvertWithFx);
        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    // ──────────────────────────────────────────────
    // 신규 추가 (prev=null, current!=null)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("prev=null, current!=null 이면 신규 MeasurePotential + Detail을 저장한다")
    void updatePotentialPlan_newPotential_insertsNewRecords() {
        // given
        Long measureId = 1L;
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);

        PotentialPlanDetailItemRequest detailItem = new PotentialPlanDetailItemRequest();
        detailItem.setYear(2026);
        detailItem.setAmountJan(BigDecimal.valueOf(500));
        detailItem.setAmountFeb(BigDecimal.valueOf(600));
        detailItem.setTotalAmount(BigDecimal.valueOf(1100));

        PotentialPlanChangeSnapshot current = new PotentialPlanChangeSnapshot();
        current.setAccountCode("ACC-NEW");
        current.setAccountName("New Account");
        current.setDetailList(List.of(detailItem));

        PotentialPlanChangeDto change = new PotentialPlanChangeDto();
        change.setPrev(null);
        change.setCurrent(current);
        command.setChanges(Map.of(1L, change));

        // 기존에 동일 accountCode 없음
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(Collections.emptyList());

        MeasurePotential savedPotential = new MeasurePotential();
        savedPotential.setId(99L);
        when(measurePotentialCommandPort.save(any(MeasurePotential.class)))
                .thenReturn(savedPotential);

        // when
        potentialPlanUpdateService.updatePotentialPlan(command);

        // then - MeasurePotential 저장 확인
        verify(measurePotentialCommandPort).save(potentialCaptor.capture());
        MeasurePotential capturedPotential = potentialCaptor.getValue();
        assertEquals(measureId, capturedPotential.getNodeMeasureId());
        assertEquals("ACC-NEW", capturedPotential.getMeasureAccountCode());
        assertEquals("New Account", capturedPotential.getMeasureAccountName());
        assertEquals(true, capturedPotential.getIsActive());
        assertEquals("user1", capturedPotential.getRegId());

        // then - MeasurePotentialDetail 저장 확인
        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        List<MeasurePotentialDetail> savedDetails = detailListCaptor.getValue();
        assertEquals(1, savedDetails.size());

        MeasurePotentialDetail savedDetail = savedDetails.get(0);
        assertEquals(99L, savedDetail.getMeasurePotentialId());
        assertEquals(2026, savedDetail.getYear());
        assertEquals(BigDecimal.valueOf(500), savedDetail.getAmountJan());
        assertEquals(BigDecimal.valueOf(600), savedDetail.getAmountFeb());
        assertEquals(BigDecimal.valueOf(1100), savedDetail.getTotalAmount());
        assertEquals("user1", savedDetail.getRegId());
    }

    @Test
    @DisplayName("신규 추가 시 동일 accountCode가 이미 존재하면 저장하지 않는다")
    void updatePotentialPlan_newPotential_duplicateAccountCode_skips() {
        // given
        Long measureId = 1L;
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);

        PotentialPlanChangeSnapshot current = new PotentialPlanChangeSnapshot();
        current.setAccountCode("ACC-EXISTING");
        current.setAccountName("Existing Account");

        PotentialPlanChangeDto change = new PotentialPlanChangeDto();
        change.setPrev(null);
        change.setCurrent(current);
        command.setChanges(Map.of(1L, change));

        // 동일 accountCode가 이미 존재
        MeasurePotential existingPotential = new MeasurePotential();
        existingPotential.setId(10L);
        existingPotential.setMeasureAccountCode("ACC-EXISTING");
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(existingPotential));

        // when
        potentialPlanUpdateService.updatePotentialPlan(command);

        // then - 저장하지 않음
        verify(measurePotentialCommandPort, never()).save(any(MeasurePotential.class));
        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    // ──────────────────────────────────────────────
    // accountCode 변경 (prev!=null, current!=null)
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("prev!=null, current!=null 이면 기존 MeasurePotential의 accountCode/Name을 변경한다")
    void updatePotentialPlan_accountCodeChange_updatesExisting() {
        // given
        Long measureId = 1L;
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);

        PotentialPlanChangeSnapshot prev = new PotentialPlanChangeSnapshot();
        prev.setAccountCode("ACC-OLD");

        PotentialPlanChangeSnapshot current = new PotentialPlanChangeSnapshot();
        current.setAccountCode("ACC-NEW");
        current.setAccountName("New Account Name");

        PotentialPlanChangeDto change = new PotentialPlanChangeDto();
        change.setPrev(prev);
        change.setCurrent(current);
        command.setChanges(Map.of(1L, change));

        MeasurePotential existingPotential = new MeasurePotential();
        existingPotential.setId(10L);
        existingPotential.setMeasureAccountCode("ACC-OLD");
        existingPotential.setMeasureAccountName("Old Account Name");
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(existingPotential));

        when(measurePotentialCommandPort.save(any(MeasurePotential.class)))
                .thenReturn(existingPotential);

        // when
        potentialPlanUpdateService.updatePotentialPlan(command);

        // then
        verify(measurePotentialCommandPort).save(potentialCaptor.capture());
        MeasurePotential capturedPotential = potentialCaptor.getValue();
        assertEquals("ACC-NEW", capturedPotential.getMeasureAccountCode());
        assertEquals("New Account Name", capturedPotential.getMeasureAccountName());
        assertEquals("user1", capturedPotential.getUpdId());
        assertEquals(mockNow, capturedPotential.getUpdDtm());
    }

    @Test
    @DisplayName("accountCode 변경 시 prev의 accountCode와 일치하는 Potential이 없으면 아무것도 하지 않는다")
    void updatePotentialPlan_accountCodeChange_noMatchingPotential_skips() {
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(1L);

        PotentialPlanChangeSnapshot prev = new PotentialPlanChangeSnapshot();
        prev.setAccountCode("ACC-NOTEXIST");

        PotentialPlanChangeSnapshot current = new PotentialPlanChangeSnapshot();
        current.setAccountCode("ACC-NEW");
        current.setAccountName("New Account Name");

        PotentialPlanChangeDto change = new PotentialPlanChangeDto();
        change.setPrev(prev);
        change.setCurrent(current);
        command.setChanges(Map.of(1L, change));

        MeasurePotential existingPotential = new MeasurePotential();
        existingPotential.setId(10L);
        existingPotential.setMeasureAccountCode("ACC-OTHER");
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L))
                .thenReturn(List.of(existingPotential));

        potentialPlanUpdateService.updatePotentialPlan(command);

        verify(measurePotentialCommandPort, never()).save(any(MeasurePotential.class));
    }

    // ──────────────────────────────────────────────
    // 통화 변경 + changes 동시 처리
    // ──────────────────────────────────────────────

    @Test
    @DisplayName("통화 변경과 신규 추가가 동시에 요청되면 둘 다 처리한다")
    void updatePotentialPlan_currencyChangeAndNewPotential_bothExecuted() {
        // given
        Long measureId = 1L;
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);
        command.setFromCurrencyCode("USD");
        command.setToCurrencyCode("KRW");

        // 통화 변경용 기존 데이터
        MeasurePotential existingPotential = new MeasurePotential();
        existingPotential.setId(10L);
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(existingPotential));

        MeasurePotentialDetail existingDetail = new MeasurePotentialDetail();
        existingDetail.setId(100L);
        existingDetail.setMeasurePotentialId(10L);
        existingDetail.setYear(2026);
        existingDetail.setAmountJan(BigDecimal.valueOf(100));
        existingDetail.setTotalAmount(BigDecimal.valueOf(100));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L)))
                .thenReturn(List.of(existingDetail));

        PotentialDetailAmounts converted = PotentialDetailAmounts.builder()
                .id(100L).year(2026)
                .amountJan(BigDecimal.valueOf(130000))
                .totalAmount(BigDecimal.valueOf(130000))
                .build();
        when(potentialDataConvertWithFx.convertList(anyList(), eq(0L), eq("USD"), eq("KRW")))
                .thenReturn(List.of(converted));

        // 신규 추가용 changes (detailList null → Potential만 저장)
        PotentialPlanChangeSnapshot current = new PotentialPlanChangeSnapshot();
        current.setAccountCode("ACC-NEW");
        current.setAccountName("New Account");
        current.setDetailList(null);

        PotentialPlanChangeDto change = new PotentialPlanChangeDto();
        change.setPrev(null);
        change.setCurrent(current);
        command.setChanges(Map.of(1L, change));

        MeasurePotential savedPotential = new MeasurePotential();
        savedPotential.setId(99L);
        when(measurePotentialCommandPort.save(any(MeasurePotential.class)))
                .thenReturn(savedPotential);

        // when
        potentialPlanUpdateService.updatePotentialPlan(command);

        // then - 통화 변환 saveAll 호출됨
        verify(measurePotentialDetailRepository).saveAll(anyList());
        // then - 신규 Potential 저장됨
        verify(measurePotentialCommandPort).save(any(MeasurePotential.class));
    }
}
