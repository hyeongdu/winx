package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.PotentialExecutionQueryService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PotentialExecutionQueryServiceTest {

        @InjectMocks
        private PotentialExecutionQueryService potentialExecutionQueryService;

        @Mock
        private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;

        @Mock
        private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

        @Mock
        private MeasurePotentialQueryPort measurePotentialQueryPort;

        @Mock
        private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

        @Test
        @DisplayName("NodeMeasureId로 Potential Plan과 Execution 리스트를 함께 조회한다")
        void getPotentialsTest() {
                // given
                Long nodeMeasureId = 10L;

                // Plan Data Mocking
                MeasurePotentialPlan mockPlan = new MeasurePotentialPlan();
                mockPlan.setId(100L);
                mockPlan.setTrackingId(1);
                mockPlan.setMeasureAccountCode("ACC_01");
                mockPlan.setMeasureAccountName("Account 1");

                MeasurePotentialPlanDetail mockPlanDetail = new MeasurePotentialPlanDetail();
                mockPlanDetail.setId(1000L);
                mockPlanDetail.setYear(2026);
                mockPlanDetail.setAmountJan(BigDecimal.valueOf(100));
                mockPlanDetail.setAmountFeb(BigDecimal.valueOf(200));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(mockPlan));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L))
                                .thenReturn(List.of(mockPlanDetail));

                // Execution (Act/FC) Data Mocking
                MeasurePotential mockPotential = new MeasurePotential();
                mockPotential.setId(200L);
                mockPotential.setTrackingId(2);
                mockPotential.setMeasureAccountCode("ACC_02");
                mockPotential.setMeasureAccountName("Account 2");

                MeasurePotentialDetail mockDetail = new MeasurePotentialDetail();
                mockDetail.setId(2000L);
                mockDetail.setYear(2026);
                mockDetail.setAmountJan(BigDecimal.valueOf(300));
                mockDetail.setAmountFeb(BigDecimal.valueOf(400));

                when(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                                .thenReturn(List.of(mockPotential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(mockDetail));

                // when
                PotentialExecutionSectionResponse response = potentialExecutionQueryService
                                .getPotentials(nodeMeasureId);

                // then
                assertThat(response).isNotNull();

                // Plan Assertions
                assertThat(response.getPlanList()).hasSize(1);
                var planResponse = response.getPlanList().get(0);
                assertThat(planResponse.getId()).isEqualTo(100L);
                assertThat(planResponse.getMeasureAccountCode()).isEqualTo("ACC_01");
                assertThat(planResponse.getDetails()).hasSize(1);
                assertThat(planResponse.getDetails().get(0).getAmountJan()).isEqualTo(BigDecimal.valueOf(100));

                // Plan Editable Flags
                assertThat(planResponse.getDetails().get(0).isEditableJan()).isFalse();

                // Execution Assertions
                assertThat(response.getExecutionList()).hasSize(1);
                var executionResponse = response.getExecutionList().get(0);
                assertThat(executionResponse.getId()).isEqualTo(200L);
                assertThat(executionResponse.getMeasureAccountCode()).isEqualTo("ACC_02");
                assertThat(executionResponse.getDetails()).hasSize(1);
                assertThat(executionResponse.getDetails().get(0).getAmountJan()).isEqualTo(BigDecimal.valueOf(300));

                // Execution Editable Flags
                assertThat(executionResponse.getDetails().get(0).isEditableJan()).isTrue();
        }
}
