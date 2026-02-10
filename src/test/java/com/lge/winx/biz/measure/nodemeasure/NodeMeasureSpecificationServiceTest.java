package com.lge.winx.biz.measure.nodemeasure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureSpecificationService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@Slf4j
@ExtendWith(MockitoExtension.class)
class NodeMeasureSpecificationServiceTest {

    @Mock
    private NodeMeasureRepository nodeMeasureRepository;

    @Mock
    private UserQueryPort userQueryPort;

    @Mock
    private MeasureTaskPlanQueryPort measureTaskPlanQueryPort;

    @Mock
    private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;

    @Mock
    private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

    @InjectMocks
    private NodeMeasureSpecificationService nodeMeasureSpecificationService;

    @Test
    void getSpecification_logsResponse() throws Exception {
        NodeMeasure measure = createMeasure();
        MeasureTaskPlan task = createTaskPlan();
        MeasurePotentialPlan plan = createPotentialPlan();
        MeasurePotentialPlanDetail detail = createPotentialPlanDetail();

        when(nodeMeasureRepository.findById(1L)).thenReturn(Optional.of(measure));
        when(userQueryPort.findById(10L)).thenReturn(Optional.of(createUser(10L, "Leader")));
        when(userQueryPort.findById(11L)).thenReturn(Optional.of(createUser(11L, "Controller")));
        when(measureTaskPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(task));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L)).thenReturn(List.of(detail));

        SpecificationSectionResponse response = nodeMeasureSpecificationService.getSpecification(1L, "ko");

        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        log.info("SpecificationSectionResponse: {}", mapper.writeValueAsString(response));
    }

    private NodeMeasure createMeasure() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setModuleLeaderId(10L);
        measure.setModuleControllerId(11L);
        measure.setMeasureFrequencyCode("FREQ01");
        measure.setMeasureCustomizedCode("CUST01");
        measure.setMeasureAccountCode("ACC01");
        measure.setDescription("desc");
        measure.setAssumptionOfMeasure("assumption");
        return measure;
    }

    private MeasureTaskPlan createTaskPlan() {
        MeasureTaskPlan task = new MeasureTaskPlan();
        task.setAction("Action Plan 1");
        task.setRemarks("Remark 1");
        task.setStartDate(LocalDate.of(2025, 1, 1));
        task.setEndDate(LocalDate.of(2025, 1, 10));
        return task;
    }

    private MeasurePotentialPlan createPotentialPlan() {
        MeasurePotentialPlan plan = new MeasurePotentialPlan();
        plan.setId(100L);
        return plan;
    }

    private MeasurePotentialPlanDetail createPotentialPlanDetail() {
        MeasurePotentialPlanDetail detail = new MeasurePotentialPlanDetail();
        detail.setYear(2025);
        detail.setAmountJan(new BigDecimal("1.00"));
        detail.setAmountFeb(new BigDecimal("2.00"));
        detail.setAmountMar(new BigDecimal("3.00"));
        detail.setAmountApr(new BigDecimal("4.00"));
        detail.setAmountMay(new BigDecimal("5.00"));
        detail.setAmountJun(new BigDecimal("6.00"));
        detail.setAmountJul(new BigDecimal("7.00"));
        detail.setAmountAug(new BigDecimal("8.00"));
        detail.setAmountSep(new BigDecimal("9.00"));
        detail.setAmountOct(new BigDecimal("10.00"));
        detail.setAmountNov(new BigDecimal("11.00"));
        detail.setAmountDec(new BigDecimal("12.00"));
        return detail;
    }

    private User createUser(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        return user;
    }
}