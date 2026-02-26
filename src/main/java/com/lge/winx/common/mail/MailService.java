package com.lge.winx.common.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Locale;
import java.util.Map;

/**
 * 공통 메일 발송 서비스
 *
 * <p>
 * 메일 발송 기능이 필요한 도메인 서비스에서 이 클래스를 주입받아 사용하세요.
 * </p>
 *
 * <h3>사용 예시</h3>
 *
 * <pre>
 * // 1. 단순 텍스트 메일
 * mailService.sendSimpleMail("user@example.com", "제목", "본문");
 *
 * // 2. HTML 메일 (직접 HTML 작성)
 * mailService.sendHtmlMail("user@example.com", "제목", "<h1>HTML 본문</h1>");
 *
 * // 3. DTO 기반 템플릿 메일 (권장)
 * NotificationMailDto dto = NotificationMailDto.builder()
 *         .recipientName("홍길동")
 *         .title("알림 제목")
 *         .message("알림 내용")
 *         .actionUrl("https://winx.lge.com/...")
 *         .build();
 * mailService.sendTemplateMail(to, "[WinX] 알림", NotificationMailDto.TEMPLATE, dto);
 *
 * // 4. Map 기반 템플릿 메일 (레거시 / 동적 변수)
 * Map&lt;String, Object&gt; vars = new HashMap&lt;&gt;();
 * vars.put("recipientName", "홍길동");
 * mailService.sendTemplateMail("user@example.com", "알림 제목", "mail/notification", vars);
 * </pre>
 *
 * <h3>템플릿 경로</h3>
 *
 * <pre>
 * src/main/resources/templates/mail/
 *   ├── notification.html      - 일반 알림       → NotificationMailDto
 *   └── approval-request.html  - 결재 요청 알림  → ApprovalRequestMailDto
 * </pre>
 *
 * <p>
 * build.gradle 의존성 필요:
 *
 * <pre>
 * implementation 'org.springframework.boot:spring-boot-starter-mail'
 * implementation 'org.springframework.boot:spring-boot-starter-thymeleaf'
 * </pre>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    /**
     * 단순 텍스트 메일 발송
     *
     * @param to      수신자 이메일
     * @param subject 제목
     * @param text    본문 (plain text)
     */
    public void sendSimpleMail(String to, String subject, String text) {
        log.info("[Mail] 텍스트 메일 발송 → to={}, subject={}", to, subject);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
        log.info("[Mail] 발송 완료 → to={}", to);
    }

    /**
     * HTML 메일 발송 (HTML을 직접 전달)
     *
     * @param to       수신자 이메일
     * @param subject  제목
     * @param htmlBody 본문 (HTML 문자열)
     * @throws MessagingException 메일 구성 실패 시
     */
    @SuppressWarnings("null")
    public void sendHtmlMail(String to, String subject, String htmlBody) throws MessagingException {
        log.info("[Mail] HTML 메일 발송 → to={}, subject={}", to, subject);
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
        log.info("[Mail] 발송 완료 → to={}", to);
    }

    /**
     * DTO 기반 Thymeleaf 템플릿 메일 발송 (권장)
     *
     * <p>
     * DTO 객체를 {@code dto} 키로 Thymeleaf Context 에 바인딩합니다.
     * 템플릿에서 {@code ${dto.recipientName}} 형태로 접근하세요.
     * </p>
     *
     * @param to           수신자 이메일
     * @param subject      제목
     * @param templateName 템플릿 경로 (예: {@code NotificationMailDto.TEMPLATE})
     * @param dto          템플릿 변수 DTO ({@link NotificationMailDto},
     *                     {@link ApprovalRequestMailDto} 등)
     * @throws MessagingException 메일 구성 실패 시
     */
    public void sendTemplateMail(String to, String subject, String templateName,
            Object dto) throws MessagingException {
        log.info("[Mail] DTO 템플릿 메일 발송 → to={}, subject={}, template={}, dto={}",
                to, subject, templateName, dto.getClass().getSimpleName());

        Context context = new Context(Locale.KOREAN);
        context.setVariable("subject", subject);
        context.setVariable("dto", dto);

        String htmlBody = templateEngine.process(templateName, context);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
        log.info("[Mail] 발송 완료 → to={}", to);
    }

    /**
     * Map 기반 Thymeleaf 템플릿 메일 발송 (레거시)
     *
     * <p>
     * 동적으로 변수가 결정되는 경우 또는 레거시 코드 호환용입니다.
     * 새로운 코드는 DTO 기반 오버로드를 사용하세요.
     * </p>
     *
     * @param to           수신자 이메일
     * @param subject      제목
     * @param templateName 템플릿 경로 (예: {@code "mail/notification"})
     * @param variables    템플릿에 전달할 변수 맵 (Thymeleaf ${변수명} 으로 참조)
     * @throws MessagingException 메일 구성 실패 시
     */
    public void sendTemplateMail(String to, String subject, String templateName,
            Map<String, Object> variables) throws MessagingException {
        log.info("[Mail] Map 템플릿 메일 발송 → to={}, subject={}, template={}", to, subject, templateName);

        Context context = new Context(Locale.KOREAN);
        context.setVariable("subject", subject);
        if (variables != null) {
            variables.forEach(context::setVariable);
        }

        String htmlBody = templateEngine.process(templateName, context);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
        log.info("[Mail] 발송 완료 → to={}", to);
    }
}
