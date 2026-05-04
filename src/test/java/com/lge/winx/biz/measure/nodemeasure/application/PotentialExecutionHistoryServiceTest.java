package com.lge.winx.biz.measure.nodemeasure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PotentialExecutionHistoryServiceTest {

    @Mock
    private MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;

    @Mock
    private UserExistenceUseCase userExistenceUseCase;

    @Mock
    private LookUpCodeQueryPort lookUpCodeQueryPort;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @InjectMocks
    private PotentialExecutionHistoryService potentialExecutionHistoryService;

    @BeforeEach
    void stubMeasureAccess() {
        NodeMeasure m = new NodeMeasure();
        m.setId(1L);
        m.setNodeBusinessId(100L);
        when(nodeMeasureQueryPort.findById(1L)).thenReturn(Optional.of(m));
        doNothing()
                .when(measureSecurityContentAccessEnsureUseCase)
                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
    }

    @Test
    @DisplayName("이력이 없으면 빈 페이지를 반환한다")
    void getPotentialHistory_whenNoHistory_thenReturnsEmptyPage() {
        Long nodeMeasureId = 1L;
        Pageable pageable = PageRequest.of(0, 10);

        when(measurePotentialHistoryQueryPort.findAllHistoryByNodeMeasureId(nodeMeasureId))
                .thenReturn(Collections.emptyList());

        Page<PotentialHistoryItemResponse> result =
                potentialExecutionHistoryService.getPotentialHistory(nodeMeasureId, pageable);

        assertThat(result.isEmpty()).isTrue();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("헤더 1건에 연도 detail이 여러 건이면 목록에는 accountCodes 1줄·year는 null")
    void getPotentialHistory_oneHeaderMultipleYears_singleAccountRowYearNull() {
        Long nodeMeasureId = 1L;
        Pageable pageable = PageRequest.of(0, 10);

        MeasurePotentialHistory h1 = new MeasurePotentialHistory();
        h1.setId(10L);
        h1.setMeasurePotentialId(100L);
        h1.setNodeMeasureId(nodeMeasureId);
        h1.setVersion(1);
        h1.setMeasureAccountCode("ACC-1");
        h1.setRegDtm(LocalDateTime.parse("2026-03-29T18:00:00"));
        h1.setRegId("x");
        h1.setIsChanged(true);
        h1.setIsChangedMeasureAccountCode(false);

        when(measurePotentialHistoryQueryPort.findAllHistoryByNodeMeasureId(nodeMeasureId)).thenReturn(List.of(h1));

        MeasurePotentialDetailHistory d1 = new MeasurePotentialDetailHistory();
        d1.setMeasurePotentialHistoryId(10L);
        d1.setYear(2025);
        MeasurePotentialDetailHistory d2 = new MeasurePotentialDetailHistory();
        d2.setMeasurePotentialHistoryId(10L);
        d2.setYear(2026);

        when(measurePotentialHistoryQueryPort.findDetailsByHistoryIds(anyList()))
                .thenReturn(List.of(d1, d2));

        MeasureAccount acc = new MeasureAccount();
        acc.setCode("ACC-1");
        acc.setName("제상품매출");
        when(lookUpCodeQueryPort.findMeasureAccountsByCodes(anySet())).thenReturn(Map.of("ACC-1", acc));

        when(userExistenceUseCase.findAllById(anyIterable())).thenReturn(Collections.emptyList());

        Page<PotentialHistoryItemResponse> result =
                potentialExecutionHistoryService.getPotentialHistory(nodeMeasureId, pageable);

        assertThat(result.getContent()).hasSize(1);
        PotentialHistoryItemResponse row = result.getContent().get(0);
        assertThat(row.getVersion()).isEqualTo(1);
        assertThat(row.getHistoryId()).isEqualTo(10L);
        assertThat(row.getPotentialChangeType().getCode()).isEqualTo(ComPotentialChangeTypeCode.UPDATE.getCode());
        assertThat(row.getAccountCodes()).hasSize(1);
        assertThat(row.getAccountCodes().get(0).getHistoryId()).isEqualTo(10L);
        assertThat(row.getAccountCodes().get(0).getYear()).isNull();
        assertThat(row.getAccountCodes().get(0).getIsChanged()).isTrue();
    }
}
