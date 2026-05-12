package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionDeadlineReminderMailUseCase;
import com.lge.winx.biz.measure.submission.domain.DeadlineDateResolver;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.dto.SubmissionDeadlineReminderMailDto;
import com.lge.winx.mail.enums.MailTemplate;
import com.lge.winx.shared.AppClock;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 제출 마감 N일 전 도래 알림 메일 일배치 Service.
 * <p>
 * 활성 DeadlineSetting 조회 → 마감일이 오늘+N일인 사업 선별 → 해당 사업의 IL2/IL3/IL4·START 과제의
 * measure_owner별·사업별 1통씩 메일 발송. N은 설정 {@code scheduler.global.jobs.submissionDeadlineReminder.daysBefore} 로 지정.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubmissionDeadlineReminderMailService implements SubmissionDeadlineReminderMailUseCase {

    private static final DateTimeFormatter DEADLINE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final List<String> TARGET_LEVEL_CODES = List.of(
            MeasureLevelCode.IL2.getCode(),
            MeasureLevelCode.IL3.getCode(),
            MeasureLevelCode.IL4.getCode()
    );

    @Value("${scheduler.global.jobs.submissionDeadlineReminder.daysBefore:7}")
    private int daysBefore;
    @Value("${app.base-url:}")
    private String appBaseUrl;
    @Value("${app.email-url:}")
    private String appEmailUrl;

    private final DeadlineSettingQueryPort deadlineSettingQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserQueryPort userQueryPort;
    private final BusinessCardQueryPort businessCardQueryPort;
    private final SendTemplateMailUseCase sendTemplateMailUseCase;

    @Override
    @Transactional(readOnly = true)
    public void execute() {
        log.info("[SubmissionDeadlineReminder] Daily deadline reminder mail job started (daysBefore={})", daysBefore);

        // 마감일이 오늘+N일인 사업 ID → 마감일 시각
        Map<Long, java.time.LocalDateTime> businessIdToDeadline = resolveBusinessIdsWithDeadlineInDays(daysBefore);
        if (businessIdToDeadline.isEmpty()) {
            log.info("[SubmissionDeadlineReminder] No business with deadline in {} days. Skip.", daysBefore);
            log.info("[SubmissionDeadlineReminder] Daily deadline reminder mail job finished");
            return;
        }

        // 비즈니스별 마감일 로그 (사업명 조회)
        List<Long> businessIdsForLog = businessIdToDeadline.keySet().stream().toList();
        Map<Long, String> businessIdToName = businessCardQueryPort
                .findActiveBusinessesByIdsOrderByName(businessIdsForLog)
                .stream()
                .collect(Collectors.toMap(NodeBusiness::getId, b -> b.getName() != null ? b.getName() : ""));
        businessIdToDeadline.forEach((businessId, deadline) ->
                log.info("[SubmissionDeadlineReminder] businessId={}, businessName={}, deadline={}",
                        businessId, businessIdToName.getOrDefault(businessId, "(unknown)"), deadline.format(DEADLINE_FORMAT)));

        // (measureOwnerId, nodeBusinessId) 조합 수집 — 사업당 owner당 1통
        Set<OwnerBusinessKey> targets = collectOwnerBusinessTargets(businessIdToDeadline.keySet());
        if (targets.isEmpty()) {
            log.info("[SubmissionDeadlineReminder] No measure owners to notify. Skip.");
            log.info("[SubmissionDeadlineReminder] Daily deadline reminder mail job finished");
            return;
        }

        // 사용자·사업 일괄 조회
        Set<Long> ownerIds = targets.stream().map(OwnerBusinessKey::ownerId).collect(Collectors.toSet());
        Set<Long> businessIds = targets.stream().map(OwnerBusinessKey::businessId).collect(Collectors.toSet());
        Map<Long, User> userMap = userQueryPort.findAllById(ownerIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, NodeBusiness> businessMap = businessCardQueryPort
                .findActiveBusinessesByIdsOrderByName(businessIds.stream().toList())
                .stream()
                .collect(Collectors.toMap(NodeBusiness::getId, b -> b));

        // 메일 발송
        int sent = 0;
        for (OwnerBusinessKey key : targets) {
            User user = userMap.get(key.ownerId());
            List<String> toEmails = resolveUserEmails(user);
            if (toEmails.isEmpty()) {
                continue;
            }
            String businessName = businessMap.containsKey(key.businessId())
                    ? businessMap.get(key.businessId()).getName()
                    : "";
            java.time.LocalDateTime deadline = businessIdToDeadline.get(key.businessId());
            String deadlineText = deadline != null ? deadline.format(DEADLINE_FORMAT) : "";

            SubmissionDeadlineReminderMailDto dto = SubmissionDeadlineReminderMailDto.builder()
                    .recipientName(user.getName() != null ? user.getName() : "")
                    .businessName(businessName)
                    .deadlineText(deadlineText)
                    .link(buildSubmissionMonitoringLink(key.businessId()))
                    .build();
            sendTemplateMailUseCase.send(toEmails, null, MailTemplate.SUBMISSION_DEADLINE_REMINDER, dto);
            sent++;
        }

        log.info("[SubmissionDeadlineReminder] Sent {} reminder mail(s). Job finished.", sent);
    }

    /** 활성 마감 설정 중 마감일이 오늘+N일인 사업 ID → 마감일 시각 매핑 */
    private Map<Long, java.time.LocalDateTime> resolveBusinessIdsWithDeadlineInDays(int daysBeforeDeadline) {
        java.time.LocalDate targetDate = AppClock.today().plusDays(daysBeforeDeadline);
        List<DeadlineSetting> allActive = deadlineSettingQueryPort.findAllActive();
        Map<Long, java.time.LocalDateTime> result = new HashMap<>();
        for (DeadlineSetting setting : allActive) {
            java.time.LocalDateTime deadline = DeadlineDateResolver.resolve(setting);
            if (deadline.toLocalDate().equals(targetDate)) {
                result.put(setting.getNodeBusinessId(), deadline);
            }
        }
        return result;
    }

    /** 해당 사업들의 IL2/IL3/IL4·START 과제 기준 (ownerId, businessId) 집합 */
    private Set<OwnerBusinessKey> collectOwnerBusinessTargets(Set<Long> businessIds) {
        String statusCode = ComMeasureStatusCode.START.getCode();
        Set<OwnerBusinessKey> keys = new HashSet<>();
        for (Long businessId : businessIds) {
            List<NodeMeasure> measures = nodeMeasureQueryPort
                    .findByNodeBusinessIdAndMeasureLevelCodeInAndMeasureStatusCodeAndIsActiveTrue(
                            businessId, TARGET_LEVEL_CODES, statusCode);
            for (NodeMeasure m : measures) {
                if (m.getMeasureOwnerId() != null) {
                    keys.add(new OwnerBusinessKey(m.getMeasureOwnerId(), businessId));
                }
            }
        }
        return keys;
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

    private List<String> resolveUserEmails(User user) {
        if (user == null) {
            return List.of();
        }
        return java.util.stream.Stream.of(user.getEmail(), user.getSecondaryEmail())
                .filter(email -> email != null && !email.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private record OwnerBusinessKey(Long ownerId, Long businessId) {}
}
