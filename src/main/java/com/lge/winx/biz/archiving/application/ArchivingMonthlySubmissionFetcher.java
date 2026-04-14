package com.lge.winx.biz.archiving.application;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monthly Submission 데이터를 REQUIRES_NEW 트랜잭션으로 격리하여 조회.
 * ArchivingCreateService의 외부 트랜잭션에 영향을 주지 않기 위해 분리.
 * @PreAuthorize 없는 getSubmissionsInternal()을 통해 내부 호출 시 인가 예외를 방지한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArchivingMonthlySubmissionFetcher {

    private final SubmissionMonitoringQueryUseCase submissionMonitoringQueryUseCase;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<SubmissionMonitoringSubmissionPageResponse.Item> fetch(Long nodeBusinessId, String lang) {
        try {
            List<SubmissionMonitoringSubmissionPageResponse.Item> items =
                    submissionMonitoringQueryUseCase.getSubmissionsInternal(nodeBusinessId, lang);
            log.info("Monthly Submission 데이터 조회 완료 - nodeBusinessId={}, count={}", nodeBusinessId, items.size());
            return items;
        } catch (Exception e) {
            log.warn("Monthly Submission 데이터 조회 실패 - nodeBusinessId={}", nodeBusinessId, e);
            return new ArrayList<>();
        }
    }
}
