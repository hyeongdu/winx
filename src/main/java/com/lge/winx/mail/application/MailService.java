package com.lge.winx.mail.application;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.enums.MailTemplate;

import java.util.Locale;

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

    /** DB 불명확 시 임시: 실제 수신자 대신 이 주소로 발송. 나중에 주석 처리 후 요청자(to) 사용 */
    private static final String TEMP_OVERRIDE_TO = "ifos.dev@gmail.com";

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final UserQueryPort userQueryPort;

    @Override
    public void send(Long userId, MailTemplate template, Object data) {
        String to = userQueryPort.findById(userId)
                .map(User::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .orElse(null);
        if (to == null) {
            log.error("[Mail] 수신자 이메일을 찾을 수 없어 발송 생략. userId={}, template={}", userId, template.getTemplateName());
            return;
        }
        send(to, template, data);
    }

    @Override
    public void send(String to, MailTemplate template, Object data) {
        String subject = template.getSubject();
        String templateName = template.getTemplateName();

        // TODO: DB 확정 후 제거. 그때는 아래 한 줄 주석 처리하고 actualTo = to 사용
        String actualTo = TEMP_OVERRIDE_TO;

        log.info("[Mail] 템플릿 메일 발송 → to={} (actualTo={}), template={}, subject={}", to, actualTo, templateName, subject);

        try {
            Context context = new Context(Locale.KOREAN);
            context.setVariable("subject", subject);
            context.setVariable(CONTEXT_VARIABLE_DATA, data);

            String htmlBody = templateEngine.process(templateName, context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(actualTo);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);

            log.info("[Mail] 발송 완료 → to={}", actualTo);
        } catch (Exception e) {
            log.error("[Mail] 메일 발송 실패. to={}, actualTo={}, template={}, subject={}", to, actualTo, templateName, subject, e);
        }
    }
}
