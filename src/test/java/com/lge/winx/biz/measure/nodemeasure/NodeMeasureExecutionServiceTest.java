package com.lge.winx.biz.measure.nodemeasure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureExecutionService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import lombok.extern.slf4j.Slf4j;

import static org.mockito.Mockito.when;

@Slf4j
@ExtendWith(MockitoExtension.class)
class NodeMeasureExecutionServiceTest {

    @Mock
    private MeasureTaskQueryPort measureTaskQueryPort;

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

    @Mock
    private MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @InjectMocks
    private NodeMeasureExecutionService nodeMeasureExecutionService;

    @Test
    void getExecution_logsResponse() throws Exception {
        MeasureTask task = createTask();
        MeasurePotential potential = createPotential();
        MeasurePotentialDetail detail = createPotentialDetail();

        when(measureTaskQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(task));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(potential));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(100L)).thenReturn(List.of(detail));
        when(measureApprovalHistoryQueryUseCase.getApprovalHistoryByMeasureAndLevel(1L, "02", "ko"))
                .thenReturn(List.of(new ApprovalHistoryItemDto()));

        ExecutionSectionResponse response = nodeMeasureExecutionService.getExecution(1L, "ko");

        ObjectMapper mapper = new ObjectMapper();
        mapper.findAndRegisterModules();
        log.info("ExecutionSectionResponse: {}", mapper.writeValueAsString(response));
    }

    private MeasureTask createTask() {
        MeasureTask task = new MeasureTask();
        task.setAction("Action 1");
        task.setRemarks("Remark 1");
        task.setStartDate(LocalDate.of(2025, 1, 1));
        task.setEndDate(LocalDate.of(2025, 1, 10));
        return task;
    }

    private MeasurePotential createPotential() {
        MeasurePotential potential = new MeasurePotential();
        potential.setId(100L);
        return potential;
    }

    private MeasurePotentialDetail createPotentialDetail() {
        MeasurePotentialDetail detail = new MeasurePotentialDetail();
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
}