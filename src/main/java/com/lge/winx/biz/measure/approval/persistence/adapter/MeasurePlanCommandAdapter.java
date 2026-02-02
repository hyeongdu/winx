package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import com.lge.winx.biz.measure.approval.persistence.port.MeasurePlanCommandPort;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

/**
 * 01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 시 task plan, potential plan 등록/수정 및 첨부파일 저장 Adapter (스텁).
 * measure 쪽에서 measure_task_plan, measure_potential_plan, measure_potential_plan_detail 및 파일 저장 연동 예정.
 */
@Slf4j
@Repository
public class MeasurePlanCommandAdapter implements MeasurePlanCommandPort {

    @Override
    public void savePlanForApprovalRequest(Long nodeMeasureId, CreatePlanApprovalRequest request, List<MultipartFile> docList) {
        // TODO: MEASURE 쪽 - task plan, potential plan 등록/수정 및 docList 파일 저장 연동
        log.debug("savePlanForApprovalRequest nodeMeasureId={} taskPlanList={} potentialPlanList={} docList={} (stub)",
                nodeMeasureId,
                request.getTaskPlanList() != null ? request.getTaskPlanList().size() : 0,
                request.getPotentialPlanList() != null ? request.getPotentialPlanList().size() : 0,
                docList != null ? docList.size() : 0);
    }
}
