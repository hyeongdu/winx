package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasurePotentialHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
class PotentialExecutionSaveServiceTest {

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

    @Mock
    private MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;

    @Mock
    private MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;

    @Mock
    private MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;

    @Mock
    private MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;

    @Mock
    private MeasurePotentialHistoryMapper measurePotentialHistoryMapper;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasureLogCommandPort measureLogCommandPort;

    @InjectMocks
    private PotentialExecutionSaveService potentialExecutionSaveService;

    @Captor
    private ArgumentCaptor<MeasurePotentialDetail> detailArgumentCaptor;

    @Captor
    private ArgumentCaptor<MeasurePotential> potentialArgumentCaptor;

    @Captor
    private ArgumentCaptor<MeasurePotentialHistoryCreateCommand> commandCaptor;

    private MockedStatic<ContextInfoUtil> mockContextInfoUtil;
    private MockedStatic<AppClock> mockAppClock;
    private LocalDateTime mockNow;

    @BeforeEach
    void setUp() {
        mockContextInfoUtil = mockStatic(ContextInfoUtil.class);
        mockContextInfoUtil.when(ContextInfoUtil::getContextMemberNoToString).thenReturn("user1");

        mockNow = LocalDateTime.of(2024, 1, 1, 12, 0);
        mockAppClock = mockStatic(AppClock.class);
        mockAppClock.when(AppClock::nowDateTime).thenReturn(mockNow);
    }

    @AfterEach
    void tearDown() {
        mockContextInfoUtil.close();
        mockAppClock.close();
    }

    @Test
    @DisplayName("신규 Potential을 생성하고 History를 저장한다 (null과 비교 시 isChanged true)")
    void createPotential_savesAndCreatesHistory() {
        // given
        Long nodeMeasureId = 1L;
        SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
        request.setNodeMeasureId(nodeMeasureId);

        SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
        // ID가 null이면 신규 생성
        itemReq.setYear(2024);
        itemReq.setMeasureAccountCode("ACC-1");
        itemReq.setMeasureAccountName("Account 1");
        itemReq.setAmountJan(BigDecimal.valueOf(100)); // 신규 등록
        itemReq.setTotalAmount(BigDecimal.valueOf(100));

        request.setPotentials(List.of(itemReq));

        MeasurePotential savedPotential = new MeasurePotential();
        savedPotential.setId(100L);
        savedPotential.setTrackingId(1);
        when(measurePotentialQueryPort.save(any(MeasurePotential.class))).thenReturn(savedPotential);
        when(measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(nodeMeasureId)).thenReturn(Optional.of(5));

        NodeMeasure measure = new NodeMeasure();
        measure.setId(nodeMeasureId);
        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
        when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

        MeasurePotentialDetail savedDetail = new MeasurePotentialDetail();
        savedDetail.setId(200L);
        when(measurePotentialDetailCommandPort.save(any(MeasurePotentialDetail.class))).thenReturn(savedDetail);

        MeasurePotentialHistory history = new MeasurePotentialHistory();
        history.setId(300L);
        when(measurePotentialHistoryMapper.toHistoryEntity(any())).thenReturn(history);
        when(measurePotentialHistoryCommandPort.save(history)).thenReturn(history);

        MeasurePotentialDetailHistory detailHistory = new MeasurePotentialDetailHistory();
        when(measurePotentialHistoryMapper.toDetailHistoryEntity(any(), anyInt(), any(), any(), any()))
                .thenReturn(detailHistory);

        // when
        potentialExecutionSaveService.savePotentials(request);

        // then
        // 1. Potential 저장 확인 (trackingId가 max인 5 + 1 = 6이 되어야 함)
        verify(measurePotentialQueryPort).save(potentialArgumentCaptor.capture());
        MeasurePotential capturedPotential = potentialArgumentCaptor.getValue();
        assertThat(capturedPotential.getNodeMeasureId()).isEqualTo(nodeMeasureId);
        assertThat(capturedPotential.getTrackingId()).isEqualTo(6);

        // 2. Command 확인
        verify(measurePotentialHistoryMapper).toHistoryEntity(commandCaptor.capture());
        MeasurePotentialHistoryCreateCommand command = commandCaptor.getValue();
        assertThat(command.getMeasurePotentialId()).isEqualTo(100L);
        assertThat(command.getVersion()).isEqualTo(1); // 신규이므로 1
        assertThat(command.getDetail().getAmountJan()).isEqualTo(BigDecimal.valueOf(100));
        assertThat(command.getDetail().isChangedJan()).isTrue(); // 기존 값이 null이었으므로 변경된 것으로 간주됨
    }

    @Test
    @DisplayName("기존 Potential의 실적을 업데이트하고 History 버전을 올려 병합 저장한다")
    void updatePotential_savesAndCreatesHistoryWithIncreasedVersion() {
        // given
        Long nodeMeasureId = 1L;
        SavePotentialExecutionRequest request = new SavePotentialExecutionRequest();
        request.setNodeMeasureId(nodeMeasureId);

        SavePotentialExecutionItemRequest itemReq = new SavePotentialExecutionItemRequest();
        itemReq.setId(10L);
        itemReq.setDetailId(20L); // Detail ID 기준 변경점 체크
        itemReq.setYear(2024);
        itemReq.setAmountJan(BigDecimal.valueOf(200)); // 100 -> 200 (변경됨)
        itemReq.setAmountFeb(BigDecimal.valueOf(50)); // 50 -> 50 (변경 안됨)
        itemReq.setTotalAmount(BigDecimal.valueOf(250)); // 150 -> 250 (변경됨)
        request.setPotentials(List.of(itemReq));

        MeasurePotential originalPotential = new MeasurePotential();
        originalPotential.setId(10L);
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                .thenReturn(List.of(originalPotential));

        NodeMeasure measure = new NodeMeasure();
        measure.setId(nodeMeasureId);
        measure.setMeasureLevelCode(MeasureLevelCode.IL2.getCode());
        when(nodeMeasureQueryPort.findById(nodeMeasureId)).thenReturn(Optional.of(measure));

        MeasurePotentialDetail originalDetail = new MeasurePotentialDetail();
        originalDetail.setId(20L);
        originalDetail.setYear(2024);
        originalDetail.setAmountJan(BigDecimal.valueOf(100));
        originalDetail.setAmountFeb(BigDecimal.valueOf(50));
        originalDetail.setTotalAmount(BigDecimal.valueOf(150));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L))
                .thenReturn(List.of(originalDetail));

        when(measurePotentialHistoryQueryPort.findMaxVersionByMeasurePotentialId(10L))
                .thenReturn(Optional.of(3)); // 기존 버전이 3

        MeasurePotentialHistory history = new MeasurePotentialHistory();
        history.setId(300L);
        when(measurePotentialHistoryMapper.toHistoryEntity(any())).thenReturn(history);
        when(measurePotentialHistoryCommandPort.save(any())).thenReturn(history);

        MeasurePotentialDetailHistory detailHistory = new MeasurePotentialDetailHistory();
        when(measurePotentialHistoryMapper.toDetailHistoryEntity(any(), anyInt(), any(), any(), any()))
                .thenReturn(detailHistory);

        // when
        potentialExecutionSaveService.savePotentials(request);

        // then
        // 1. Detail 데이터가 요청값으로 업데이트 되었는지 확인
        verify(measurePotentialDetailCommandPort).save(detailArgumentCaptor.capture());
        MeasurePotentialDetail capturedDetail = detailArgumentCaptor.getValue();
        assertThat(capturedDetail.getAmountJan()).isEqualTo(BigDecimal.valueOf(200));

        // 2. Command에 버전 증가 (3 -> 4) 및 비교 로직 결과 확인
        verify(measurePotentialHistoryMapper).toHistoryEntity(commandCaptor.capture());
        MeasurePotentialHistoryCreateCommand command = commandCaptor.getValue();
        assertThat(command.getVersion()).isEqualTo(4);

        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        assertThat(detailCmd.isChangedJan()).isTrue();
        assertThat(detailCmd.isChangedFeb()).isFalse(); // 동일하므로 변경안됨
        assertThat(detailCmd.isChangedTotalAmount()).isTrue();

        // 3. MeasureLog 저장 확인 (POTENTIAL_UPDATE)
        verify(measureLogCommandPort).save(
                nodeMeasureId,
                MeasureLevelCode.IL2.getCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode(),
                300L);
    }
}
