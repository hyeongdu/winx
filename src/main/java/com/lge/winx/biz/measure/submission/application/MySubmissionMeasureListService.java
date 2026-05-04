package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.request.MySubmissionMeasureListRequest;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionMeasureListUseCase;
import com.lge.winx.biz.measure.submission.domain.DeadlineDateResolver;
import com.lge.winx.biz.measure.submission.domain.MeasureSubmitPolicy;
import com.lge.winx.biz.measure.submission.persistence.dto.MySubmissionMeasureDto;
import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

        private final MySubmissionMeasureQueryPort mySubmissionMeasureQueryPort;
        private final DeadlineSettingQueryPort deadlineSettingQueryPort;
        private final UserBusinessRoleResolver userBusinessRoleResolver;

        @Override
        public Page<MySubmissionMeasureItemResponse> getMySubmissionMeasures(MySubmissionMeasureListRequest request) {
                Long userId = ContextInfoUtil.getContextMemberNoToLong();
                Long businessId = request.getBusinessId();

                Role role = userBusinessRoleResolver.findRole(userId, businessId).orElse(null);
                if (role == null) {
                        return Page.empty();
                }

                LocalDate today = AppClock.today();
                int year = today.getYear();
                int month = today.getMonthValue();

                Integer yearFilter = request.getYear();

                boolean hasTarget = request.getMeasureId() != null || request.getTargetTrackingId() != null;
                int page = hasTarget
                                ? resolveTargetPage(request, role, userId, businessId, year, month, yearFilter)
                                : request.getPage();
                String sort = hasTarget ? "regDtm,desc" : request.getSort();

                var pageable = PageRequest.of(page, request.getSize());

                Page<MySubmissionMeasureDto> measurePage = fetchMeasures(
                                role, userId, businessId, request.getSearch(), year, month, yearFilter,
                                sort, pageable);

                DeadlineSetting deadlineSetting = measurePage.isEmpty() ? null
                                : deadlineSettingQueryPort.findActiveByBusinessId(businessId).orElse(null);

                return measurePage.map(dto -> mapToResponse(dto, deadlineSetting));
        }

        private int resolveTargetPage(MySubmissionMeasureListRequest request, Role role, Long userId,
                        Long businessId, int year, int month, Integer yearFilter) {
                Long ownerId = (role == Role.PMO || role == Role.ADMIN) ? null : userId;
                return mySubmissionMeasureQueryPort.findDefaultSortPageOf(
                                request.getMeasureId(), request.getTargetTrackingId(),
                                ownerId, businessId,
                                SUBMISSION_STATUS_CODE, SUBMISSION_LEVEL_CODES,
                                request.getSearch(), year, month, yearFilter, request.getSize());
        }

        private Page<MySubmissionMeasureDto> fetchMeasures(Role role, Long userId, Long businessId, String search,
                        int year, int month, Integer yearFilter, String sort, org.springframework.data.domain.Pageable pageable) {
                if (role == Role.PMO || role == Role.ADMIN) {
                        return mySubmissionMeasureQueryPort.findPageByBusinessOrderBySubmission(
                                        businessId, SUBMISSION_STATUS_CODE, SUBMISSION_LEVEL_CODES, search, year, month,
                                        yearFilter, sort, pageable);
                }
                return mySubmissionMeasureQueryPort.findPageByOwnerAndBusinessOrderBySubmission(
                                userId, businessId, SUBMISSION_STATUS_CODE, SUBMISSION_LEVEL_CODES, search, year, month,
                                yearFilter, sort, pageable);
        }

        private MySubmissionMeasureItemResponse mapToResponse(MySubmissionMeasureDto dto, DeadlineSetting setting) {
                LocalDateTime deadline = DeadlineDateResolver.resolve(setting);
                boolean canSubmit = MeasureSubmitPolicy.canSubmit(dto.getMeasureStatusCode(), dto.getMeasureLevelCode(), setting);

                return MySubmissionMeasureItemResponse.builder()
                                .measureId(dto.getMeasureId())
                                .trackingId(dto.getTrackingId())
                                .measureName(dto.getMeasureName())
                                .isSecure(Boolean.TRUE.equals(dto.getSecure()))
                                .measureStatus(ComMeasureStatusCode.fromCode(dto.getMeasureStatusCode()).getName())
                                .isSubmitted(dto.getIsSubmitted())
                                .submissionId(dto.getSubmissionId())
                                .comment(dto.getComment())
                                .deadline(deadline)
                                .canSubmit(canSubmit)
                                .build();
        }
}
