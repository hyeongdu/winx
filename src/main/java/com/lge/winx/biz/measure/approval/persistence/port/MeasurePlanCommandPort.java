package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.api.dto.CreatePlanApprovalRequest;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/**
 * 01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 시 measure task plan, potential plan 등록/수정 및 첨부파일 저장.
 * approval → measure 영역 호출 (MeasurePort). 파일 저장도 MEASURE 쪽에서 처리.
 */
public interface MeasurePlanCommandPort {

    /**
     * client에서 받은 task plan, potential plan 데이터 및 첨부파일을 measure 쪽에 등록(또는 수정) 요청.
     * 파일 저장은 MEASURE 쪽에서 처리.
     *
     * @param nodeMeasureId 승인 대상 measure ID
     * @param request       CreatePlanApprovalRequest (taskPlanList, potentialPlanList, comment 등)
     * @param docList       첨부파일 목록 (null 가능, MEASURE 쪽에서 저장 처리)
     */
    void savePlanForApprovalRequest(Long nodeMeasureId, CreatePlanApprovalRequest request, List<MultipartFile> docList);
}
