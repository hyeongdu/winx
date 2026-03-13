package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Apply 단계만 별도 트랜잭션(REQUIRES_NEW)으로 실행.
 * Apply에서 예외가 나도 바깥 트랜잭션(응답 저장·시스템 로그)은 커밋할 수 있도록 함.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadApplyExecutor {

    private final MassUploadApplyService massUploadApplyService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MassUploadApplyResult runInNewTransaction(Long businessId,
                                                     Map<String, MeasureTaskPotentialDto> map,
                                                     MassUploadValidationResult validationResult) {
        int appliedCount = validationResult != null && validationResult.getAppliedItems() != null
                ? validationResult.getAppliedItems().size() : 0;
        log.info("[MassUpload] apply start (new tx) | businessId={} appliedCount={}", businessId, appliedCount);
        try {
            MassUploadApplyResult result = massUploadApplyService.apply(businessId, map, validationResult);
            log.info("[MassUpload] apply done (new tx) | businessId={} mappingCodeToTrackingIdSize={}",
                    businessId, result.getMappingCodeToTrackingId() != null ? result.getMappingCodeToTrackingId().size() : 0);
            return result;
        } catch (Exception e) {
            log.error("[MassUpload] apply failed (new tx) | businessId={} appliedCount={} exception={} message={}",
                    businessId, appliedCount, e.getClass().getName(), e.getMessage(), e);
            if (e.getCause() != null) {
                log.error("[MassUpload] apply cause | causeClass={} causeMessage={}", e.getCause().getClass().getName(), e.getCause().getMessage(), e.getCause());
            }
            throw e;
        }
    }
}
