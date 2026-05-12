package com.lge.winx.mail.application;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.enums.MailTemplate;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 메일 발송 서비스 (SMTP)
 *
 * <p>
 * {@link SendTemplateMailUseCase} 구현체. enum으로 템플릿·제목을 관리하며,
 * 템플릿 내부에서는 무조건 {@code data.xxx} 로 데이터를 읽습니다.
 * </p>
 *
 * <p>
 * 사용: {@code sendTemplateMailUseCase.send(to, MailTemplate.APPROVAL, data);}
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService implements SendTemplateMailUseCase {

    private static final String CONTEXT_VARIABLE_DATA = "data";

    private static final String SUBJECT = "subject";

    /** DB 불명확 시 임시: 실제 수신자 대신 이 주소로 발송. 나중에 주석 처리 후 요청자(to) 사용 */
    private static final String TEMP_OVERRIDE_TO = "ifos.dev@gmail.com";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final UserQueryPort userQueryPort;

    @Value("${spring.mail.enabled:true}")
    private boolean mailEnabled;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Override
    public boolean send(Long userId, MailTemplate template, Object data) {
        List<String> toList = userQueryPort.findById(userId)
                .map(this::resolveUserEmails)
                .orElse(List.of());
        if (toList.isEmpty()) {
            log.error("[Mail] 수신자 이메일을 찾을 수 없어 발송 생략. userId={}, template={}", userId, template.getTemplateName());
            return false;
        }
        return send(toList, null, template, data);
    }

    @Override
    public boolean send(String to, MailTemplate template, Object data) {
        return send(to, template.getSubject(), template, data);
    }

    @Override
    public boolean send(String to, String subject, MailTemplate template, Object data) {
        if (!mailEnabled) {
            log.debug("[Mail] 메일 발송 비활성화(mail.enabled=false). to={}, template={}", to, template.getTemplateName());
            // QA 확인용: 실제 발송 비활성화 상태에서 발송 예정 수신자를 로그로 확인한다.
            log.info("[Mail][QA] 메일 발송 비활성화(mail.enabled=false). to={}, template={}, subject={}",
                    to, template.getTemplateName(), subject);
            return false;
        }
        String resolvedSubject = subject != null && !subject.isBlank() ? subject : template.getSubject();
        String templateName = template.getTemplateName();

        // TODO: DB 확정 후 제거. 그때는 아래 한 줄 주석 처리하고 actualTo = to 사용
        String actualTo = to;

        log.info("[Mail] 템플릿 메일 발송 → to={} (actualTo={}), template={}, subject={}", to, actualTo, templateName, resolvedSubject);

        try {
            String htmlBody = processTemplate(template, data, resolvedSubject);
            boolean result = sendMessage(List.of(actualTo), null, resolvedSubject, htmlBody);
            return result;
        } catch (Exception e) {
            log.error("[Mail] 메일 발송 실패. to={}, actualTo={}, template={}, subject={}", to, actualTo, templateName, resolvedSubject, e);
            return false;
        }
    }

    @Override
    public boolean send(List<String> toList, List<String> ccList, MailTemplate template, Object data) {
        return send(toList, ccList, template.getSubject(), template, data);
    }

    @Override
    public boolean send(List<String> toList, List<String> ccList, String subject, MailTemplate template, Object data) {
        if (!mailEnabled) {
            log.debug("[Mail] 메일 발송 비활성화(mail.enabled=false). toList={}, template={}", toList, template.getTemplateName());
            // QA 확인용: 실제 발송 비활성화 상태에서 발송 예정 수신자를 로그로 확인한다.
            log.info("[Mail][QA] 메일 발송 비활성화(mail.enabled=false). toList={}, ccList={}, template={}, subject={}",
                    toList, ccList, template.getTemplateName(), subject);
            return false;
        }
        String resolvedSubject = subject != null && !subject.isBlank() ? subject : template.getSubject();
        String htmlBody = processTemplate(template, data, resolvedSubject);
        List<String> validTo = filterValidEmails(toList);
        if (validTo.isEmpty()) {
            log.warn("[Mail] 유효한 수신자 없음. toList={}, template={}", toList, template.getTemplateName());
            return false;
        }
        List<String> validCc = ccList != null ? filterValidEmails(ccList) : null;
        // TODO: DB 확정 후 제거. 단건 send(String)과 동일하게 임시 수신자 1곳으로만 발송(일배치·To+CC 메일 포함)
        List<String> real_ccList = ccList;
        List<String> real_toList = toList;
        log.info("[Mail] 템플릿 메일 발송 → toList={}, ccList={}, template={}, subject={}",
                validTo, validCc,  template.getTemplateName(), resolvedSubject);
        return sendMessage(real_toList, real_ccList, resolvedSubject, htmlBody);
    }

    @Override
    public boolean sendToUserIds(List<Long> toUserIdList, List<Long> ccUserIdList, MailTemplate template, Object data) {
        return sendToUserIds(toUserIdList, ccUserIdList, template.getSubject(), template, data);
    }

    @Override
    public boolean sendToUserIds(List<Long> toUserIdList, List<Long> ccUserIdList, String subject, MailTemplate template, Object data) {
        List<Long> allIds = Stream.concat(
                        (toUserIdList != null ? toUserIdList.stream() : Stream.empty()),
                        (ccUserIdList != null ? ccUserIdList.stream() : Stream.empty()))
                .distinct()
                .toList();
        Map<Long, List<String>> userIdToEmails = resolveUserIdToEmailsMap(allIds);
        List<String> toEmails = mapUserIdsToEmails(toUserIdList, userIdToEmails);
        List<String> ccEmails = ccUserIdList != null ? mapUserIdsToEmails(ccUserIdList, userIdToEmails) : null;
        return send(toEmails, ccEmails, subject, template, data);
    }

    /** 사용자 ID 목록 1회 조회 → userId → 이메일 맵 (이메일 없는 사용자 제외) */
    private Map<Long, List<String>> resolveUserIdToEmailsMap(List<Long> userIdList) {
        if (userIdList == null || userIdList.isEmpty()) {
            return Map.of();
        }
        return userQueryPort.findAllById(userIdList).stream()
                .map(user -> Map.entry(user.getId(), resolveUserEmails(user)))
                .filter(entry -> !entry.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a));
    }

    /** userId 목록 순서대로 맵에서 이메일 추출 */
    private List<String> mapUserIdsToEmails(List<Long> userIdList, Map<Long, List<String>> userIdToEmails) {
        if (userIdList == null || userIdList.isEmpty()) {
            return List.of();
        }
        return userIdList.stream()
                .flatMap(userId -> userIdToEmails.getOrDefault(userId, List.of()).stream())
                .filter(email -> email != null && !email.isBlank())
                .distinct()
                .toList();
    }

    private List<String> resolveUserEmails(User user) {
        if (user == null) {
            return List.of();
        }
        return Stream.of(user.getEmail(), user.getSecondaryEmail())
                .filter(email -> email != null && !email.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    private String processTemplate(MailTemplate template, Object data, String subject) {
        Context context = new Context(Locale.KOREAN);
        context.setVariable(SUBJECT, subject);
        context.setVariable(CONTEXT_VARIABLE_DATA, data);
        return templateEngine.process(template.getTemplateName(), context);
    }

    private List<String> filterValidEmails(List<String> emails) {
        if (emails == null) {
            return List.of();
        }
        return emails.stream()
                .filter(e -> e != null && !e.isBlank())
                .toList();
    }

    private boolean sendMessage(List<String> toList, List<String> ccList, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailUsername);
            helper.setTo(toList.toArray(new String[0]));
            if (ccList != null && !ccList.isEmpty()) {
                helper.setCc(ccList.toArray(new String[0]));
            }
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("[Mail] 발송 완료 → to={}, cc={}", toList, ccList);
            return true;
        } catch (Exception e) {
            log.error("[Mail] 메일 발송 실패. to={}, cc={}, subject={}", toList, ccList, subject, e);
            return false;
        }
    }
}
