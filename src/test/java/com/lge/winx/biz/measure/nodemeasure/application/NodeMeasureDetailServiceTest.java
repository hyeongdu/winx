package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryItemDto;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalStatusDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalStatusQueryPort;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class NodeMeasureDetailServiceTest {

    @Autowired
    private MeasureApprovalStatusQueryPort measureApprovalStatusQueryPort;

    @Autowired
    private MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @Test
    void test() {

        List<ApprovalHistoryItemDto> data = measureApprovalHistoryQueryUseCase.getApprovalHistoryByMeasureAndLevel(48L,
                                                                                                                 "00",
                                                                                                                 "ko");

        log.info("data: {}", data);

    }

    @Test
    void tset2() {

        Optional<MeasureApprovalStatusDto> data = measureApprovalStatusQueryPort
                .findCurrentRequestApprovalByMeasureIdAndFromLevel(48L, "00");

        log.info("data: {}", data.get());

        data = measureApprovalStatusQueryPort
                .findCurrentRequestApprovalByMeasureIdAndFromLevel(48L, "01");

        log.info("data: {}", data.get());
    }

}