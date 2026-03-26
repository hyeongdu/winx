package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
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

        private static final List<String> SUBMISSION_LEVEL_CODES = List.of(
                        MeasureLevelCode.IL2.getCode(),
                        MeasureLevelCode.IL3.getCode(),
                        MeasureLevelCode.IL4.getCode());

        private static final String SUBMISSION_STATUS_CODE = ComMeasureStatusCode.START.getCode();

        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
        private final DeadlineSettingQueryPort deadlineSettingQueryPort;
        private final UserBusinessRoleResolver userBusinessRoleResolver;

        @Override
        public List<MySubmissionMeasureItemResponse> getMySubmissionMeasures(Long businessId, String search) {
                Long userId = ContextInfoUtil.getContextMemberNoToLong();

                Role role = userBusinessRoleResolver.findRole(userId, businessId).orElse(null);
                if (role == null) {
                        return List.of();
                }

                List<NodeMeasure> measures = fetchMeasures(role, userId, businessId, search);
                if (measures.isEmpty()) {
                        return List.of();
                }

                List<Long> measureIds = measures.stream().map(NodeMeasure::getId).toList();

                LocalDate today = AppClock.today();
                Map<Long, MeasureSubmission> submissionMap = measureSubmissionQueryPort
                                .findCurrentMonthGroupedByNodeMeasureIds(
                                                measureIds, today.getYear(), today.getMonthValue());

                DeadlineSetting deadlineSetting = deadlineSettingQueryPort
                                .findActiveByBusinessId(businessId)
                                .orElse(null);

                return measures.stream()
                                .map(measure -> mapToResponse(measure, submissionMap.get(measure.getId()),
                                                deadlineSetting))
                                .toList();
        }

        private List<NodeMeasure> fetchMeasures(Role role, Long userId, Long businessId, String search) {
                if (role == Role.PMO || role == Role.ADMIN) {
                        return nodeMeasureQueryPort.findByBusinessIdAndStatusAndLevel(
                                        businessId, SUBMISSION_STATUS_CODE, SUBMISSION_LEVEL_CODES, search);
                }
                if (role == Role.MEASURE_OWNER) {
                        return nodeMeasureQueryPort.findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
                                        userId, businessId, SUBMISSION_STATUS_CODE, SUBMISSION_LEVEL_CODES, search);
                }
                return List.of();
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
