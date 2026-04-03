package com.lge.winx.biz.measure.nodemeasure.application.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.shared.AppClock;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
class NodeMeasurePotentialSnapshotUpdaterTest {

    @Mock private MeasurePotentialQueryPort measurePotentialQueryPort;
    @Mock private MeasurePotentialCommandPort measurePotentialCommandPort;
    @Mock private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    @Mock private MeasurePotentialDetailRepository measurePotentialDetailRepository;
    @Mock private PotentialDataConvertWithFx potentialDataConvertWithFx;
    @Mock private NodeMeasureQueryPort nodeMeasureQueryPort;

    @InjectMocks private NodeMeasurePotentialSnapshotUpdater updater;

    @Captor private ArgumentCaptor<List<MeasurePotentialDetail>> detailListCaptor;

    private MockedStatic<AppClock> mockAppClock;
    private LocalDateTime mockNow;

    @BeforeEach
    void setUp() {
        mockNow = LocalDateTime.of(2026, 1, 1, 12, 0);
        mockAppClock = mockStatic(AppClock.class);
        mockAppClock.when(AppClock::nowDateTime).thenReturn(mockNow);
    }

    @AfterEach
    void tearDown() {
        mockAppClock.close();
    }

    // ── helpers ──────────────────────────────────────────

    private PotentialPlanUpdateCommand currencyOnlyCommand(Long measureId, String from, String to) {
        PotentialPlanUpdateCommand cmd = new PotentialPlanUpdateCommand();
        cmd.setMeasureId(measureId);
        cmd.setFromCurrencyCode(from);
        cmd.setToCurrencyCode(to);
        return cmd;
    }

    private NodeMeasure measure(Long id) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        return m;
    }

    private MeasurePotential potential(Long id, Long measureId) {
        MeasurePotential p = new MeasurePotential();
        p.setId(id);
        p.setNodeMeasureId(measureId);
        return p;
    }

    /**
     * amountJan만 설정하고 나머지 월은 null. totalAmount는 의도적으로 미설정(scaleDetailAmounts가 재계산).
     */
    private MeasurePotentialDetail detail(Long id, Long potentialId, BigDecimal amountJan) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(id);
        d.setMeasurePotentialId(potentialId);
        d.setYear(2026);
        d.setAmountJan(amountJan);
        return d;
    }

    // ── 단위 스케일 변환 (applyUnitScaleToExistingDetails) ──

    @Test
    @DisplayName("KRW → USD: 기존 detail amountJan에 ÷1000 배율 적용 후 saveAll")
    void unitScale_krwToUsd_dividesByThousand() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail existingDetail = detail(100L, 10L, new BigDecimal("1000000.0000"));

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        MeasurePotentialDetail saved = detailListCaptor.getValue().get(0);
        assertThat(saved.getAmountJan()).isEqualByComparingTo("1000.0000");
        assertThat(saved.getUpdId()).isEqualTo("user1");
        assertThat(saved.getUpdDtm()).isEqualTo(mockNow);
    }

    @Test
    @DisplayName("KRW → EUR: 기존 detail amountJan에 ÷1000 배율 적용")
    void unitScale_krwToEur_dividesByThousand() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail existingDetail = detail(100L, 10L, new BigDecimal("2000000.0000"));

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "EUR"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        assertThat(detailListCaptor.getValue().get(0).getAmountJan()).isEqualByComparingTo("2000.0000");
    }

    @Test
    @DisplayName("USD → KRW: 기존 detail amountJan에 ×1000 배율 적용")
    void unitScale_usdToKrw_multipliesByThousand() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail existingDetail = detail(100L, 10L, new BigDecimal("500.0000"));

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "USD", "KRW"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        assertThat(detailListCaptor.getValue().get(0).getAmountJan()).isEqualByComparingTo("500000.0000");
    }

    @Test
    @DisplayName("EUR → KRW: 기존 detail amountJan에 ×1000 배율 적용")
    void unitScale_eurToKrw_multipliesByThousand() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail existingDetail = detail(100L, 10L, new BigDecimal("300.0000"));

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "EUR", "KRW"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        assertThat(detailListCaptor.getValue().get(0).getAmountJan()).isEqualByComparingTo("300000.0000");
    }

    @Test
    @DisplayName("USD → EUR: 단위 동일(K)이므로 배율 변환 없이 saveAll 호출 안 함")
    void unitScale_usdToEur_sameUnit_skips() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(Collections.emptyList());

        updater.updatePotential(currencyOnlyCommand(measureId, "USD", "EUR"), "user1");

        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("from/to 통화가 같으면 단위 변환을 수행하지 않는다")
    void unitScale_sameCurrency_skips() {
        Long measureId = 1L;

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(Collections.emptyList());

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "KRW"), "user1");

        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("currency 변경 전 기존 potential이 없으면 saveAll 하지 않는다")
    void unitScale_noExistingPotentials_skips() {
        Long measureId = 1L;

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(Collections.emptyList());

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("기존 potential에 detail이 없으면 saveAll 하지 않는다")
    void unitScale_noDetails_skips() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(Collections.emptyList());

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("amount가 null인 월은 변환 후에도 null 유지")
    void unitScale_nullAmount_remainsNull() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail existingDetail = detail(100L, 10L, null);

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        assertThat(detailListCaptor.getValue().get(0).getAmountJan()).isNull();
    }

    @Test
    @DisplayName("여러 detail이 있을 때 전체에 동일 배율을 적용한다")
    void unitScale_multipleDetails_allScaled() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);
        MeasurePotentialDetail detail1 = detail(100L, 10L, new BigDecimal("1000000.0000"));
        MeasurePotentialDetail detail2 = detail(101L, 10L, new BigDecimal("3000000.0000"));

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(detail1, detail2));

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        List<MeasurePotentialDetail> saved = detailListCaptor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved.get(0).getAmountJan()).isEqualByComparingTo("1000.0000");
        assertThat(saved.get(1).getAmountJan()).isEqualByComparingTo("3000.0000");
    }

    @Test
    @DisplayName("KRW → USD 변환 후 totalAmount가 월별 합산으로 재계산된다")
    void unitScale_krwToUsd_totalAmountRecalculated() {
        Long measureId = 1L;
        MeasurePotential existing = potential(10L, measureId);

        MeasurePotentialDetail existingDetail = new MeasurePotentialDetail();
        existingDetail.setId(100L);
        existingDetail.setMeasurePotentialId(10L);
        existingDetail.setYear(2026);
        existingDetail.setAmountJan(new BigDecimal("1000000.0000"));
        existingDetail.setAmountFeb(new BigDecimal("2000000.0000"));
        existingDetail.setTotalAmount(new BigDecimal("3000000.0000")); // 변환 전 total

        when(nodeMeasureQueryPort.findById(measureId)).thenReturn(Optional.of(measure(measureId)));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(existing));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(existingDetail));

        updater.updatePotential(currencyOnlyCommand(measureId, "KRW", "USD"), "user1");

        verify(measurePotentialDetailRepository).saveAll(detailListCaptor.capture());
        MeasurePotentialDetail saved = detailListCaptor.getValue().get(0);
        assertThat(saved.getAmountJan()).isEqualByComparingTo("1000.0000");
        assertThat(saved.getAmountFeb()).isEqualByComparingTo("2000.0000");
        // totalAmount = 1000 + 2000 = 3000
        assertThat(saved.getTotalAmount()).isEqualByComparingTo("3000.00");
    }
}
