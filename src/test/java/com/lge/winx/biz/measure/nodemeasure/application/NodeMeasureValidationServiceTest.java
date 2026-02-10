package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.List;
import java.time.LocalDate;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class NodeMeasureValidationServiceTest {

    @InjectMocks
    private NodeMeasureValidationService service;

    @Mock
    private NodeMeasureQueryPort nodeMeasureQueryPort;

    @Mock
    private MeasureTaskPlanQueryPort measureTaskPlanQueryPort;

    @Mock
    private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;

    @Mock
    private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

    private NodeMeasure buildValidIdentificationMeasure(Long id) {
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setId(id);
        nodeMeasure.setName("Valid Measure");
        nodeMeasure.setMeasureLevelCode("00");
        nodeMeasure.setMeasureTypeCode("Type A");
        nodeMeasure.setNodeInitiativeId(100L); // Hierarchy
        nodeMeasure.setMeasureLegalEntityCode("LE-001");
        nodeMeasure.setMeasureCostCenterCode("CC-001");
        nodeMeasure.setMeasureStatusCode("Active");
        nodeMeasure.setMeasureOwnerId(50L);
        nodeMeasure.setStartYear(2025);
        nodeMeasure.setEndYear(2026);
        return nodeMeasure;
    }

    private NodeMeasure buildValidPlanMeasure(Long id) {
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setId(id);
        nodeMeasure.setMeasureLevelCode("01");
        nodeMeasure.setModuleLeaderId(10L);
        nodeMeasure.setMeasureFrequencyCode("FREQ-1");
        nodeMeasure.setMeasureCustomizedCode("CUST-1");
        nodeMeasure.setDescription("desc");
        nodeMeasure.setModuleControllerId(11L);
        nodeMeasure.setMeasureAccountCode("ACC-1");
        nodeMeasure.setAssumptionOfMeasure("assumption");
        return nodeMeasure;
    }

    private MeasureTaskPlan buildValidTaskPlan(Long nodeMeasureId) {
        MeasureTaskPlan plan = new MeasureTaskPlan();
        plan.setNodeMeasureId(nodeMeasureId);
        plan.setAction("Action Plan");
        plan.setRemarks("Remark");
        plan.setStartDate(LocalDate.of(2025, 1, 1));
        plan.setEndDate(LocalDate.of(2025, 1, 31));
        plan.setIsActive(true);
        return plan;
    }

    private MeasurePotentialPlan buildValidPotentialPlan(Long nodeMeasureId, Long id) {
        MeasurePotentialPlan plan = new MeasurePotentialPlan();
        plan.setId(id);
        plan.setNodeMeasureId(nodeMeasureId);
        plan.setMeasureAccountCode("ACC-PLAN");
        plan.setIsActive(true);
        return plan;
    }

    private MeasurePotentialPlanDetail buildValidPotentialPlanDetail(Long planId) {
        MeasurePotentialPlanDetail detail = new MeasurePotentialPlanDetail();
        detail.setMeasurePotentialPlanId(planId);
        detail.setYear(2026);
        detail.setAmountJan(BigDecimal.ONE);
        detail.setAmountFeb(BigDecimal.ONE);
        detail.setAmountMar(BigDecimal.ONE);
        detail.setAmountApr(BigDecimal.ONE);
        detail.setAmountMay(BigDecimal.ONE);
        detail.setAmountJun(BigDecimal.ONE);
        detail.setAmountJul(BigDecimal.ONE);
        detail.setAmountAug(BigDecimal.ONE);
        detail.setAmountSep(BigDecimal.ONE);
        detail.setAmountOct(BigDecimal.ONE);
        detail.setAmountNov(BigDecimal.ONE);
        detail.setAmountDec(BigDecimal.ONE);
        return detail;
    }

    @Test
    @DisplayName("Validate successfully when all required fields are present")
    void validateCompleteness_Success() {
        // given
        Long id = 1L;
        NodeMeasure nodeMeasure = buildValidIdentificationMeasure(id);

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));

        // when
        NodeMeasure result = service.validateCompleteness(id, "00");

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(id);

        System.out.println(result);
    }

    @Test
    @DisplayName("Throw exception when required fields are missing")
    void validateCompleteness_Fail_MissingFields() {
        // given
        Long id = 1L;
        NodeMeasure nodeMeasure = new NodeMeasure();
        nodeMeasure.setId(id);
        nodeMeasure.setName("Valid Measure");
        nodeMeasure.setMeasureLevelCode("00");
        // Missing Type, Initiative, LegalEntity, Owner, Period...

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining("Measure Type")
                .hasMessageContaining("Initiative")
                .hasMessageContaining("Legal Entity")
                .hasMessageContaining("Measure Owner");

        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .extracting("errorCode")
                .isEqualTo(BaseErrorCode.INVALID_REQUEST);
    }

    @Test
    @DisplayName("Throw exception when NodeMeasure is not found")
    void validateCompleteness_Fail_NotFound() {
        // given
        Long id = 999L;
        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "00"))
                .isInstanceOf(CustomApiException.class)
                .extracting("errorCode")
                .isEqualTo(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
    }

    @Test
    @DisplayName("Validate PLAN success when section1 and task plan rows are complete")
    void validateCompleteness_Plan_Success() {
        // given
        Long id = 2L;
        NodeMeasure nodeMeasure = buildValidPlanMeasure(id);
        MeasureTaskPlan plan = buildValidTaskPlan(id);
        MeasurePotentialPlan potentialPlan = buildValidPotentialPlan(id, 100L);
        MeasurePotentialPlanDetail detail = buildValidPotentialPlanDetail(100L);

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));
        given(measureTaskPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of(plan));
        given(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of(potentialPlan));
        given(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L)).willReturn(List.of(detail));

        // when
        NodeMeasure result = service.validateCompleteness(id, "01");

        // then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(id);
    }

    @Test
    @DisplayName("Fail PLAN when task plan list is empty")
    void validateCompleteness_Plan_Fail_NoTaskPlan() {
        // given
        Long id = 3L;
        NodeMeasure nodeMeasure = buildValidPlanMeasure(id);
        MeasurePotentialPlan potentialPlan = buildValidPotentialPlan(id, 200L);
        MeasurePotentialPlanDetail detail = buildValidPotentialPlanDetail(200L);

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));
        given(measureTaskPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of());
        given(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of(potentialPlan));
        given(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(200L)).willReturn(List.of(detail));

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "01"))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining("Task Plan");
    }

    @Test
    @DisplayName("Fail PLAN when any task plan row has missing fields")
    void validateCompleteness_Plan_Fail_TaskPlanRowMissing() {
        // given
        Long id = 4L;
        NodeMeasure nodeMeasure = buildValidPlanMeasure(id);
        MeasureTaskPlan plan = buildValidTaskPlan(id);
        plan.setRemarks(null); // missing remark
        MeasurePotentialPlan potentialPlan = buildValidPotentialPlan(id, 300L);
        MeasurePotentialPlanDetail detail = buildValidPotentialPlanDetail(300L);

        given(nodeMeasureQueryPort.findById(id)).willReturn(Optional.of(nodeMeasure));
        given(measureTaskPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of(plan));
        given(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(id)).willReturn(List.of(potentialPlan));
        given(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(300L)).willReturn(List.of(detail));

        // when & then
        assertThatThrownBy(() -> service.validateCompleteness(id, "01"))
                .isInstanceOf(CustomApiException.class)
                .hasMessageContaining("Task Plan Remark");
    }
}
