package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionMeasureListUseCase;
import com.lge.winx.biz.measure.submission.domain.DeadlineDateResolver;
import com.lge.winx.biz.measure.submission.domain.MeasureSubmitPolicy;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MySubmissionMeasureListService implements MySubmissionMeasureListUseCase {

        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
        private final DeadlineSettingQueryPort deadlineSettingQueryPort;

        @Override
        public List<MySubmissionMeasureItemResponse> getMySubmissionMeasures(Long businessId, String search) {
                Long userId = ContextInfoUtil.getContextMemberNoToLong();

                // 1. START 상태 + IL2 이상 레벨인 Measure 조회
                List<NodeMeasure> myMeasures = nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                                userId, businessId,
                                ComMeasureStatusCode.START.getCode(),
                                List.of(MeasureLevelCode.IL2.getCode(), MeasureLevelCode.IL3.getCode(), MeasureLevelCode.IL4.getCode()),
                                search);

                if (myMeasures.isEmpty()) {
                        return List.of();
                }

                // 2. Measure ID 목록 추출
                List<Long> measureIds = myMeasures.stream()
                                .map(NodeMeasure::getId)
                                .toList();

                // 3. 현재 연월 기준으로 Submission 단일 조회
                // (nodeMeasureId, year, month) 유니크 제약으로 measureId당 최대 1건 보장
                LocalDate today = AppClock.today();
                Map<Long, MeasureSubmission> submissionMap = measureSubmissionQueryPort
                                .findCurrentMonthGroupedByNodeMeasureIds(
                                                measureIds, today.getYear(), today.getMonthValue());

                // 4. 활성 마감일 설정 조회
                DeadlineSetting deadlineSetting = deadlineSettingQueryPort
                                .findActiveByBusinessId(businessId)
                                .orElse(null);

                // 5. 응답 DTO 조합
                return myMeasures.stream()
                                .map(measure -> mapToResponse(measure, submissionMap.get(measure.getId()),
                                                deadlineSetting))
                                .toList();
        }

        private MySubmissionMeasureItemResponse mapToResponse(NodeMeasure measure, MeasureSubmission submission,
                        DeadlineSetting setting) {
                boolean isSubmitted = submission != null;
                Long submissionId = isSubmitted ? submission.getId() : null;
                String comment = isSubmitted ? submission.getComment() : null;

                LocalDateTime deadline = DeadlineDateResolver.resolve(setting);
                boolean canSubmit = MeasureSubmitPolicy.canSubmit(measure, setting);

                return MySubmissionMeasureItemResponse.builder()
                                .measureId(measure.getId())
                                .trackingId(measure.getTrackingId())
                                .measureName(measure.getName())
                                .measureStatus(
                                                ComMeasureStatusCode.fromCode(measure.getMeasureStatusCode()).getName())
                                .isSubmitted(isSubmitted)
                                .submissionId(submissionId)
                                .comment(comment)
                                .deadline(deadline)
                                .canSubmit(canSubmit)
                                .build();
        }

}
