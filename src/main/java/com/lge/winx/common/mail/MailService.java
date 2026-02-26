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
 * // 3. Thymeleaf 템플릿 메일 (권장)
 * Map<String, Object> vars = new HashMap<>();
 * vars.put("recipientName", "홍길동");
 * vars.put("title", "알림 제목");
 * vars.put("message", "알림 내용");
 * vars.put("actionUrl", "https://winx.lge.com/..."); // 없으면 버튼 미노출
 * mailService.sendTemplateMail("user@example.com", "알림 제목", "mail/notification", vars);
 * </pre>
 *
 * <h3>템플릿 경로</h3>
 * 
 * <pre>
 * src/main/resources/templates/mail/
 *   ├── base-layout.html       - 공통 레이아웃 (스타일 참고용)
 *   ├── notification.html      - 일반 알림
 *   └── approval-request.html  - 결재 요청 알림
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
     * Thymeleaf 템플릿 메일 발송 (권장)
     *
     * <p>
     * 템플릿 파일은 {@code src/main/resources/templates/} 기준 경로를 사용합니다.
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
        log.info("[Mail] 템플릿 메일 발송 → to={}, subject={}, template={}", to, subject, templateName);

        // Thymeleaf Context 생성 및 변수 바인딩
        Context context = new Context(Locale.KOREAN);
        context.setVariable("subject", subject);
        if (variables != null) {
            variables.forEach(context::setVariable);
        }

        // 템플릿 렌더링
        String htmlBody = templateEngine.process(templateName, context);

        // 메일 발송
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
        log.info("[Mail] 발송 완료 → to={}", to);
    }
}
