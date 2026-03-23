package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import com.querydsl.core.Tuple;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PotentialExecutionHistoryServiceTest {

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @InjectMocks
    private PotentialExecutionHistoryService potentialExecutionHistoryService;

    @Test
    @DisplayName("NodeMeasure에 활성화된 Potential이 없으면 빈 페이지를 반환한다")
    void getPotentialHistory_whenNoPotentials_thenReturnsEmptyPage() {
        // given
        Long nodeMeasureId = 1L;
        Pageable pageable = PageRequest.of(0, 10);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                .thenReturn(Collections.emptyList());

        // when
        Page<PotentialHistoryItemResponse> result = potentialExecutionHistoryService.getPotentialHistory(nodeMeasureId,
                pageable);

        // then
        assertThat(result.isEmpty()).isTrue();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("Tuple 조인 결과를 PotentialHistoryItemResponse DTO로 변환하여 페이징 조회한다")
    void getPotentialHistory_convertsTupleToResponse() {
        // given
        Long nodeMeasureId = 1L;
        Pageable pageable = PageRequest.of(0, 10);

        MeasurePotential potential = new MeasurePotential();
        potential.setId(10L);
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                .thenReturn(List.of(potential));

        MeasurePotentialHistory history = new MeasurePotentialHistory();
        history.setId(100L);
        history.setVersion(2);
        history.setTrackingId(101);
        history.setMeasureAccountCode("ACC-123");
        history.setMeasureAccountName("Test Account");
        history.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.UPDATE.getCode());
        LocalDateTime regDtm = LocalDateTime.now();
        history.setRegDtm(regDtm);
        history.setRegId("user1");

        MeasurePotentialDetailHistory detailHistory = new MeasurePotentialDetailHistory();
        detailHistory.setId(200L);
        detailHistory.setYear(2024);
        detailHistory.setAmountJan(BigDecimal.valueOf(100));
        detailHistory.setIsChangedJan(true);
        detailHistory.setTotalAmount(BigDecimal.valueOf(100));
        detailHistory.setIsChangedTotalAmount(true);

        Tuple mockTuple = mock(Tuple.class);
        when(mockTuple.get(QMeasurePotentialHistory.measurePotentialHistory)).thenReturn(history);
        when(mockTuple.get(QMeasurePotentialDetailHistory.measurePotentialDetailHistory)).thenReturn(detailHistory);

        Page<Tuple> tuplePage = new PageImpl<>(List.of(mockTuple), pageable, 1);
        when(measurePotentialHistoryQueryPort.findHistoryWithDetailByMeasurePotentialIds(anyCollection(),
                any(Pageable.class)))
                .thenReturn(tuplePage);

        User mockUser = new User();
        mockUser.setIfUserId(10L);
        mockUser.setUserName("MockUserName");
        when(userExistenceUseCase.findAllById(anyIterable())).thenReturn(List.of(mockUser));

        // when
        Page<PotentialHistoryItemResponse> result = potentialExecutionHistoryService.getPotentialHistory(nodeMeasureId,
                pageable);

        // then
        assertThat(result.getContent()).hasSize(1);
        PotentialHistoryItemResponse response = result.getContent().get(0);

        assertThat(response.getVersion()).isEqualTo(2);
        assertThat(response.getTrackingId()).isEqualTo(101);
        assertThat(response.getMeasureAccountCode()).isEqualTo("ACC-123");
        assertThat(response.getMeasureAccountName()).isEqualTo("Test Account");
        assertThat(response.getPotentialChangeType().getCode()).isEqualTo(ComPotentialChangeTypeCode.UPDATE.getCode());
        assertThat(response.getModifiedAt()).isEqualTo(regDtm);

        // Note: In the mock history, regId is "user1" which can't be parsed to Long, so
        // user mapping fails and falls back to "user1".
        // The mockUser above doesn't get used mapping-wise because "user1" parseUserId
        // returns null.
        assertThat(response.getModifiedBy()).isEqualTo("user1");

        assertThat(response.getYear()).isEqualTo(2024);
        assertThat(response.getAmountJan()).isEqualTo(BigDecimal.valueOf(100));
        assertThat(response.getIsChangedJan()).isTrue();
        assertThat(response.getTotalAmount()).isEqualTo(BigDecimal.valueOf(100));
        assertThat(response.getIsChangedTotalAmount()).isTrue();
        assertThat(response.getAmountFeb()).isNull(); // 세팅 안한 값들
    }
}
