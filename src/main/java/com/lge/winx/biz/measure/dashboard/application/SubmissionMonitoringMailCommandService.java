package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderResponse;
import com.lge.winx.biz.measure.dashboard.application.dto.SubmissionMonitoringMailTemplateData;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringMailCommandUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringMailTargetQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineQueryUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringUpdateSystemLogUseCase;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.enums.MailTemplate;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubmissionMonitoringMailCommandService implements SubmissionMonitoringMailCommandUseCase {

    private static final int MAX_NODE_MEASURE_IDS = 100;

    private static final String SUBMITTED_ALREADY = "SUBMITTED_ALREADY";
    private static final String MEASURE_NOT_FOUND = "MEASURE_NOT_FOUND";
    private static final String MEASURE_INACTIVE = "MEASURE_INACTIVE";
    private static final String OWNER_NOT_FOUND = "OWNER_NOT_FOUND";
    private static final String OWNER_USER_NOT_FOUND = "OWNER_USER_NOT_FOUND";
    private static final String OWNER_USER_INACTIVE = "OWNER_USER_INACTIVE";
    private static final String OWNER_EMAIL_NOT_FOUND = "OWNER_EMAIL_NOT_FOUND";
    private static final String MAIL_SEND_FAILED = "MAIL_SEND_FAILED";

    @Value("${app.base-url:}")
    private String appBaseUrl;
    @Value("${app.email-url:}")
    private String appEmailUrl;

    private final SubmissionMonitoringMailTargetQueryPort submissionMonitoringMailTargetQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final SendTemplateMailUseCase sendTemplateMailUseCase;
    private final SubmissionMonitoringUpdateSystemLogUseCase submissionMonitoringUpdateSystemLogUseCase;
    private final SubmissionEffectiveDeadlineQueryUseCase submissionEffectiveDeadlineQueryUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId, 'SUBMISSION_MONITORING_SEND_MAIL')")
    public SubmissionMonitoringMailReminderResponse sendMailReminders(SubmissionMonitoringMailReminderRequest request) {
        if (request == null || request.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        SubmissionEffectiveDeadlineResult deadline = submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(request.getBusinessId());
        if (!deadline.mailReminderAvailable()) {
            throw new CustomApiException(BaseErrorCode.SUBMISSION_DEADLINE_EXCEEDED);
        }

        List<Long> uniqueNodeMeasureIds = deduplicateNodeMeasureIds(request.getNodeMeasureIds());
        if (uniqueNodeMeasureIds.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeMeasureIds must not be empty.");
        }
        if (uniqueNodeMeasureIds.size() > MAX_NODE_MEASURE_IDS) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeMeasureIds must not exceed 100.");
        }

        String subject = trimRequired(request.getSubject(), "subject");
        String content = toMailHtmlContent(trimRequired(request.getContent(), "content"));

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        List<SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow> rows =
                submissionMonitoringMailTargetQueryPort.findMailTargets(request.getBusinessId(), uniqueNodeMeasureIds, year, month);
        Map<Long, User> userById = loadUsersById(rows);
        Map<Long, SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow> rowByMeasureId =
                new LinkedHashMap<>();
        for (SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow row : rows) {
            rowByMeasureId.put(row.getNodeMeasureId(), row);
        }

        List<SubmissionMonitoringMailReminderResponse.ExcludedMeasure> excludedMeasures = new ArrayList<>();
        int eligibleMeasureCount = 0;
        int sentMailCount = 0;

        for (Long nodeMeasureId : uniqueNodeMeasureIds) {
            SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow row = rowByMeasureId.get(nodeMeasureId);
            if (row == null) {
                excludedMeasures.add(toExcludedMeasure(nodeMeasureId, null, MEASURE_NOT_FOUND));
                continue;
            }
            if (!Boolean.TRUE.equals(row.getActive())) {
                excludedMeasures.add(toExcludedMeasure(row.getNodeMeasureId(), row.getTrackingId(), MEASURE_INACTIVE));
                continue;
            }
            if (row.isSubmitted()) {
                excludedMeasures.add(toExcludedMeasure(row.getNodeMeasureId(), row.getTrackingId(), SUBMITTED_ALREADY));
                continue;
            }
            if (row.getOwnerUserId() == null) {
                excludedMeasures.add(toExcludedMeasure(row.getNodeMeasureId(), row.getTrackingId(), OWNER_NOT_FOUND));
                continue;
            }

            // 기존 쿼리의 owner.isActive = true 규칙을 유지하면서,
            // 실패 원인은 "미존재 / 비활성 / 이메일 없음"으로 구분해 응답한다.
            OwnerEmailResolution ownerEmailResolution = resolveOwnerEmails(row, userById);
            if (ownerEmailResolution.reasonCode() != null) {
                excludedMeasures.add(toExcludedMeasure(
                        row.getNodeMeasureId(),
                        row.getTrackingId(),
                        ownerEmailResolution.reasonCode()));
                continue;
            }
            List<String> ownerEmails = ownerEmailResolution.emails();

            eligibleMeasureCount++;
            List<String> ccList = buildCcList(ownerEmails, row, userById);
            String link = buildSubmissionMonitoringLink(request.getBusinessId());
            SubmissionMonitoringMailTemplateData templateData =
                    new SubmissionMonitoringMailTemplateData(subject, content, link);
            boolean sent = sendTemplateMailUseCase.send(
                    ownerEmails,
                    ccList.isEmpty() ? null : ccList,
                    subject,
                    MailTemplate.SUBMISSION_UNSUBMITTED,
                    templateData);
            if (sent) {
                sentMailCount++;
            } else {
                excludedMeasures.add(toExcludedMeasure(row.getNodeMeasureId(), row.getTrackingId(), MAIL_SEND_FAILED));
            }
        }

        submissionMonitoringUpdateSystemLogUseCase.save(request.getBusinessId(), sentMailCount);

        return SubmissionMonitoringMailReminderResponse.of(
                uniqueNodeMeasureIds.size(),
                eligibleMeasureCount,
                sentMailCount,
                excludedMeasures);
    }

    private List<Long> deduplicateNodeMeasureIds(List<Long> nodeMeasureIds) {
        if (nodeMeasureIds == null) {
            return List.of();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long nodeMeasureId : nodeMeasureIds) {
            if (nodeMeasureId != null) {
                uniqueIds.add(nodeMeasureId);
            }
        }
        return new ArrayList<>(uniqueIds);
    }

    private Map<Long, User> loadUsersById(List<SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow> rows) {
        Set<Long> userIds = new HashSet<>();
        for (SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow row : rows) {
            addIfNotNull(userIds, row.getOwnerUserId());
            addIfNotNull(userIds, row.getPmoUserId());
            addIfNotNull(userIds, row.getModuleLeaderUserId());
            addIfNotNull(userIds, row.getModuleControllerUserId());
        }

        Map<Long, User> userById = new LinkedHashMap<>();
        for (User user : userExistenceUseCase.findAllById(userIds)) {
            userById.put(user.getId(), user);
        }
        return userById;
    }

    private void addIfNotNull(Set<Long> target, Long userId) {
        if (userId != null) {
            target.add(userId);
        }
    }

    private String trimRequired(String value, String fieldName) {
        if (value == null || value.trim().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private String toMailHtmlContent(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        return HtmlUtils.htmlEscape(content.trim())
                .replace("\r\n", "\n")
                .replace("\n", "<br>");
    }

    private OwnerEmailResolution resolveOwnerEmails(
            SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow row,
            Map<Long, User> userById) {
        User owner = userById.get(row.getOwnerUserId());
        if (owner == null) {
            return new OwnerEmailResolution(null, OWNER_USER_NOT_FOUND, "Measure Owner 사용자 정보를 찾을 수 없습니다.");
        }
        if (!Boolean.TRUE.equals(owner.getIsActive())) {
            return new OwnerEmailResolution(null, OWNER_USER_INACTIVE, "Measure Owner 사용자가 비활성 상태입니다.");
        }

        List<String> ownerEmails = resolveUserEmails(owner);
        if (ownerEmails.isEmpty()) {
            return new OwnerEmailResolution(null, OWNER_EMAIL_NOT_FOUND, "Measure Owner 이메일이 없습니다.");
        }
        return new OwnerEmailResolution(ownerEmails, null, null);
    }

    private List<String> buildCcList(
            List<String> ownerEmails,
            SubmissionMonitoringMailTargetQueryPort.SubmissionMonitoringMailTargetRow row,
            Map<Long, User> userById) {
        Map<String, String> uniqueEmails = new LinkedHashMap<>();
        // CC는 기존 left join + isActive = true 와 같은 의미가 되도록
        // 활성 사용자이면서 이메일이 있는 경우만 추가한다.
        addCcEmails(uniqueEmails, userById.get(row.getPmoUserId()), ownerEmails);
        addCcEmails(uniqueEmails, userById.get(row.getModuleLeaderUserId()), ownerEmails);
        addCcEmails(uniqueEmails, userById.get(row.getModuleControllerUserId()), ownerEmails);
        return new ArrayList<>(uniqueEmails.values());
    }

    private void addCcEmails(Map<String, String> uniqueEmails, User user, List<String> ownerEmails) {
        if (user == null || !Boolean.TRUE.equals(user.getIsActive())) {
            return;
        }

        for (String normalizedEmail : resolveUserEmails(user)) {
            if (containsEmailIgnoreCase(ownerEmails, normalizedEmail)) {
                continue;
            }
            uniqueEmails.putIfAbsent(normalizedEmail.toLowerCase(Locale.ROOT), normalizedEmail);
        }
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String trimmed = email.trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private List<String> resolveUserEmails(User user) {
        if (user == null) {
            return List.of();
        }
        return java.util.stream.Stream.of(user.getEmail(), user.getSecondaryEmail())
                .map(this::normalizeEmail)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
    }

    private boolean containsEmailIgnoreCase(List<String> emails, String target) {
        if (emails == null || target == null) {
            return false;
        }
        for (String email : emails) {
            if (target.equalsIgnoreCase(email)) {
                return true;
            }
        }
        return false;
    }

    private String buildSubmissionMonitoringLink(Long businessId) {
        String targetUrl = "/business/" + businessId + "/dashboard/submission-monitoring";
        if (appEmailUrl != null && !appEmailUrl.isBlank()) {
            return UriComponentsBuilder.fromUriString(appEmailUrl.trim())
                    .queryParam("targetUrl", targetUrl)
                    .build()
                    .toUriString();
        }
        if (appBaseUrl == null || appBaseUrl.isBlank()) {
            return null;
        }
        String base = appBaseUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + targetUrl;
    }

    private SubmissionMonitoringMailReminderResponse.ExcludedMeasure toExcludedMeasure(
            Long nodeMeasureId,
            String trackingId,
            String reasonCode) {
        return SubmissionMonitoringMailReminderResponse.ExcludedMeasure.of(
                nodeMeasureId,
                trackingId,
                reasonCode,
                reasonMessage(reasonCode));
    }

    private String reasonMessage(String reasonCode) {
        return switch (reasonCode) {
            case SUBMITTED_ALREADY -> "이미 제출 완료된 Measure 입니다.";
            case MEASURE_NOT_FOUND -> "존재하지 않는 Measure 입니다.";
            case MEASURE_INACTIVE -> "비활성 Measure 입니다.";
            case OWNER_NOT_FOUND -> "Measure Owner 정보를 찾을 수 없습니다.";
            case OWNER_EMAIL_NOT_FOUND -> "Measure Owner 이메일이 없습니다.";
            case MAIL_SEND_FAILED -> "메일 발송에 실패했습니다.";
            case OWNER_USER_NOT_FOUND -> "Measure Owner 사용자 정보를 찾을 수 없습니다.";
            case OWNER_USER_INACTIVE -> "Measure Owner 사용자가 비활성 상태입니다.";
            default -> "발송 대상에서 제외되었습니다.";
        };
    }
    private record OwnerEmailResolution(List<String> emails, String reasonCode, String reasonMessage) {
        private OwnerEmailResolution(List<String> emails, String reasonCode) {
            this(emails, reasonCode, null);
        }
    }
}
