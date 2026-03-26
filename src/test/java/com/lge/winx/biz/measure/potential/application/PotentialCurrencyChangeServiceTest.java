package com.lge.winx.biz.measure.potential.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.measurelog.application.component.MeasurePotentialHistoryVersionResolver;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasurePotentialHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
@DisplayName("PotentialCurrencyChangeService 테스트")
class PotentialCurrencyChangeServiceTest {

    @Mock private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock private MeasurePotentialQueryPort measurePotentialQueryPort;
    @Mock private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    @Mock private MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
    @Mock private MeasurePotentialHistoryVersionResolver measurePotentialHistoryVersionResolver;
    @Mock private MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;
    @Mock private MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;
    @Mock private MeasurePotentialHistoryMapper measurePotentialHistoryMapper;
    @Mock private MeasureLogCommandPort measureLogCommandPort;
    @Mock private PotentialDataConvertWithFx potentialDataConvertWithFx;

    @InjectMocks
    private PotentialCurrencyChangeService service;

    private static final Long NODE_MEASURE_ID = 1L;
    private static final Long NODE_BUSINESS_ID = 10L;

    @BeforeEach
    void setUpSecurityContext() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("1", "N/A", Collections.emptyList())
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ── Fixture ──────────────────────────────────────────────────────────────

    private NodeMeasure nodeMeasure(String levelCode) {
        NodeMeasure m = new NodeMeasure();
        m.setId(NODE_MEASURE_ID);
        m.setMeasureLevelCode(levelCode);
        return m;
    }

    private MeasurePotential potential(Long id) {
        MeasurePotential p = new MeasurePotential();
        p.setId(id);
        p.setNodeMeasureId(NODE_MEASURE_ID);
        p.setMeasureAccountCode("AC001");
        p.setMeasureAccountName("인건비");
        p.setTrackingId(1);
        p.setIsActive(true);
        return p;
    }

    private MeasurePotentialDetail detail(Long id, Long potentialId, BigDecimal monthAmount) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(id);
        d.setMeasurePotentialId(potentialId);
        d.setYear(2025);
        d.setAmountJan(monthAmount);
        d.setAmountFeb(monthAmount);
        d.setAmountMar(monthAmount);
        d.setAmountApr(monthAmount);
        d.setAmountMay(monthAmount);
        d.setAmountJun(monthAmount);
        d.setAmountJul(monthAmount);
        d.setAmountAug(monthAmount);
        d.setAmountSep(monthAmount);
        d.setAmountOct(monthAmount);
        d.setAmountNov(monthAmount);
        d.setAmountDec(monthAmount);
        d.setTotalAmount(monthAmount.multiply(BigDecimal.valueOf(12)));
        return d;
    }

    private PotentialDetailAmounts convertedAmounts(Long detailId, BigDecimal monthAmount) {
        return PotentialDetailAmounts.builder()
                .id(detailId)
                .year(2025)
                .amountJan(monthAmount).amountFeb(monthAmount).amountMar(monthAmount)
                .amountApr(monthAmount).amountMay(monthAmount).amountJun(monthAmount)
                .amountJul(monthAmount).amountAug(monthAmount).amountSep(monthAmount)
                .amountOct(monthAmount).amountNov(monthAmount).amountDec(monthAmount)
                .totalAmount(monthAmount.multiply(BigDecimal.valueOf(12)))
                .build();
    }

    private MeasurePotentialHistory savedHistory(Long id) {
        MeasurePotentialHistory h = new MeasurePotentialHistory();
        h.setId(id);
        return h;
    }

    // ── Early Return ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("early return 조건")
    class EarlyReturnTest {

        @Test
        @DisplayName("fromCurrency == toCurrency 이면 아무 작업도 하지 않는다")
        void sameCurrency_doesNothing() {
            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.KRW, CurrencyCode.KRW);

            verify(nodeMeasureQueryPort, never()).findById(anyLong());
            verify(measurePotentialQueryPort, never()).findActiveByNodeMeasureId(anyLong());
        }

        @Test
        @DisplayName("measure가 존재하지 않으면 CustomApiException을 던진다")
        void measureNotFound_throwsException() {
            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW))
                    .isInstanceOf(CustomApiException.class);

            verify(measurePotentialQueryPort, never()).findActiveByNodeMeasureId(anyLong());
        }

        @Test
        @DisplayName("활성 potential이 없으면 이후 처리를 하지 않는다")
        void noPotentials_earlyReturn() {
            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of());

            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            verify(measurePotentialDetailQueryPort, never()).findByMeasurePotentialIdIn(anyList());
        }

        @Test
        @DisplayName("potential detail이 없으면 변환·이력 저장을 하지 않는다")
        void noDetails_earlyReturn() {
            MeasurePotential p = potential(100L);
            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of(p));
            when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L))).thenReturn(List.of());

            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            verify(potentialDataConvertWithFx, never()).convertList(anyList(), anyLong(), anyString(), anyString());
            verify(measurePotentialHistoryCommandPort, never()).save(any());
        }
    }

    // ── Happy Path ─────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("통화 변환 및 이력·로그 저장")
    class ApplyCurrencyChangeTest {

        @Test
        @DisplayName("detail 금액이 변환되고 이력·MeasureLog가 저장된다")
        void singlePotential_convertsAndSavesHistoryAndLog() {
            // given
            MeasurePotential p = potential(100L);
            MeasurePotentialDetail d = detail(200L, 100L, new BigDecimal("1000.00"));
            PotentialDetailAmounts converted = convertedAmounts(200L, new BigDecimal("1300.00"));

            MeasurePotentialHistory historyEntity = new MeasurePotentialHistory();
            MeasurePotentialHistory savedHistoryEntity = savedHistory(999L);

            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of(p));
            when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L))).thenReturn(List.of(d));
            when(potentialDataConvertWithFx.convertList(anyList(), eq(NODE_BUSINESS_ID), eq("USD"), eq("KRW")))
                    .thenReturn(List.of(converted));
            when(measurePotentialHistoryVersionResolver.nextVersionForMeasure(NODE_MEASURE_ID)).thenReturn(0);
            when(measurePotentialHistoryMapper.toHistoryEntity(any())).thenReturn(historyEntity);
            when(measurePotentialHistoryCommandPort.save(historyEntity)).thenReturn(savedHistoryEntity);
            when(measurePotentialHistoryMapper.toDetailHistoryEntity(anyLong(), eq(0), any(), anyString(), any()))
                    .thenReturn(new MeasurePotentialDetailHistory());

            // when
            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            // then - detail 금액 변환 확인
            assertThat(d.getAmountJan()).isEqualByComparingTo("1300.00");
            assertThat(d.getAmountDec()).isEqualByComparingTo("1300.00");

            // then - history 헤더 changeTypeCode = UPDATE
            assertThat(historyEntity.getPotentialChangeTypeCode())
                    .isEqualTo(ComPotentialChangeTypeCode.UPDATE.getCode());

            // then - detail 저장, detail 이력 저장, MeasureLog 저장 각 1회
            verify(measurePotentialDetailCommandPort, times(1)).save(d);
            verify(measurePotentialDetailHistoryCommandPort, times(1)).save(any());
            verify(measureLogCommandPort, times(1)).save(
                    eq(NODE_MEASURE_ID),
                    eq("IL2"),
                    eq(ComMeasureLogTargetCode.POTENTIAL.getCode()),
                    eq(ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode()),
                    eq(999L),
                    eq(0));
        }

        @Test
        @DisplayName("버전이 없으면 0부터 시작한다")
        void noExistingVersion_startsAtZero() {
            MeasurePotential p = potential(100L);
            MeasurePotentialDetail d = detail(200L, 100L, new BigDecimal("500.00"));
            PotentialDetailAmounts converted = convertedAmounts(200L, new BigDecimal("650.00"));
            MeasurePotentialHistory historyEntity = new MeasurePotentialHistory();

            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of(p));
            when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L))).thenReturn(List.of(d));
            when(potentialDataConvertWithFx.convertList(anyList(), any(), anyString(), anyString()))
                    .thenReturn(List.of(converted));
            when(measurePotentialHistoryVersionResolver.nextVersionForMeasure(NODE_MEASURE_ID)).thenReturn(0);
            when(measurePotentialHistoryMapper.toHistoryEntity(any())).thenReturn(historyEntity);
            when(measurePotentialHistoryCommandPort.save(historyEntity)).thenReturn(savedHistory(1L));
            when(measurePotentialHistoryMapper.toDetailHistoryEntity(anyLong(), eq(0), any(), anyString(), any()))
                    .thenReturn(new MeasurePotentialDetailHistory());

            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            // version=0 로 toDetailHistoryEntity 호출됐는지 확인
            verify(measurePotentialHistoryMapper).toDetailHistoryEntity(anyLong(), eq(0), any(), anyString(), any());
        }

        @Test
        @DisplayName("potential이 여러 개면 각각 이력과 MeasureLog가 저장된다")
        void multiplePotentials_savesHistoryAndLogForEach() {
            MeasurePotential p1 = potential(100L);
            MeasurePotential p2 = potential(101L);
            p2.setId(101L);
            MeasurePotentialDetail d1 = detail(200L, 100L, new BigDecimal("1000.00"));
            MeasurePotentialDetail d2 = detail(201L, 101L, new BigDecimal("2000.00"));
            PotentialDetailAmounts c1 = convertedAmounts(200L, new BigDecimal("1300.00"));
            PotentialDetailAmounts c2 = convertedAmounts(201L, new BigDecimal("2600.00"));

            MeasurePotentialHistory h1 = savedHistory(10L);
            MeasurePotentialHistory h2 = savedHistory(11L);

            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of(p1, p2));
            when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L, 101L))).thenReturn(List.of(d1, d2));
            when(potentialDataConvertWithFx.convertList(anyList(), any(), anyString(), anyString()))
                    .thenReturn(List.of(c1, c2));
            when(measurePotentialHistoryVersionResolver.nextVersionForMeasure(NODE_MEASURE_ID)).thenReturn(0);
            when(measurePotentialHistoryMapper.toHistoryEntity(any()))
                    .thenReturn(new MeasurePotentialHistory())
                    .thenReturn(new MeasurePotentialHistory());
            when(measurePotentialHistoryCommandPort.save(any())).thenReturn(h1).thenReturn(h2);
            when(measurePotentialHistoryMapper.toDetailHistoryEntity(anyLong(), eq(0), any(), anyString(), any()))
                    .thenReturn(new MeasurePotentialDetailHistory());

            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            // history 2건, MeasureLog 2건 저장 확인
            verify(measurePotentialHistoryCommandPort, times(2)).save(any());
            verify(measureLogCommandPort, times(2)).save(anyLong(), anyString(), anyString(), anyString(), anyLong(), any());
        }

        @Test
        @DisplayName("isChanged* 가 올바르게 계산된다 - 금액이 달라지면 true")
        void isChangedFlag_trueWhenAmountDiffers() {
            MeasurePotential p = potential(100L);
            BigDecimal originalAmount = new BigDecimal("1000.00");
            BigDecimal convertedAmount = new BigDecimal("1300.00");
            MeasurePotentialDetail d = detail(200L, 100L, originalAmount);
            PotentialDetailAmounts converted = convertedAmounts(200L, convertedAmount);

            when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure("IL2")));
            when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID)).thenReturn(List.of(p));
            when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(100L))).thenReturn(List.of(d));
            when(potentialDataConvertWithFx.convertList(anyList(), any(), anyString(), anyString()))
                    .thenReturn(List.of(converted));
            when(measurePotentialHistoryVersionResolver.nextVersionForMeasure(NODE_MEASURE_ID)).thenReturn(0);
            when(measurePotentialHistoryMapper.toHistoryEntity(any())).thenReturn(new MeasurePotentialHistory());
            when(measurePotentialHistoryCommandPort.save(any())).thenReturn(savedHistory(1L));

            ArgumentCaptor<com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand.DetailCommand>
                    detailCmdCaptor = ArgumentCaptor.forClass(
                    com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand.DetailCommand.class);
            when(measurePotentialHistoryMapper.toDetailHistoryEntity(anyLong(), eq(0), detailCmdCaptor.capture(), anyString(), any()))
                    .thenReturn(new MeasurePotentialDetailHistory());

            service.applyCurrencyChange(NODE_MEASURE_ID, NODE_BUSINESS_ID, CurrencyCode.USD, CurrencyCode.KRW);

            // DetailCommand의 isChanged* 가 true인지 확인 (원본 1000 → 변환 1300으로 달라짐)
            com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd =
                    detailCmdCaptor.getValue();
            assertThat(detailCmd.isChangedJan()).isTrue();
            assertThat(detailCmd.isChangedDec()).isTrue();
            assertThat(detailCmd.isChangedTotalAmount()).isTrue();
            assertThat(detailCmd.getAmountJan()).isEqualByComparingTo(convertedAmount);
        }
    }
}
