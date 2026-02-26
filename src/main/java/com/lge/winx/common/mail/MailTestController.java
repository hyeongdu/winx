package com.lge.winx.common.mail;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 메일 발송 테스트 컨트롤러
 *
 * <p>
 * 로컬 환경({@code @Profile("local")})에서만 활성화됩니다.
 * 운영/개발 서버에는 절대 노출되지 않습니다.
 * </p>
 *
 * <h3>테스트 API 목록</h3>
 *
 * <pre>
 * GET /test/mail/simple        → 텍스트 메일 발송
 * GET /test/mail/notification  → 일반 알림 템플릿 메일 발송
 * GET /test/mail/approval      → 결재 요청 템플릿 메일 발송
 * </pre>
 */
@Profile("local")
@RestController
@RequiredArgsConstructor
@RequestMapping("/test/mail")
public class MailTestController {

    private final MailService mailService;

    /** GET /test/mail/simple?to=your@email.com */
    @GetMapping("/simple")
    public String sendSimple(@RequestParam String to) {
        mailService.sendSimpleMail(to, "[WinX] 텍스트 메일 테스트", "안녕하세요.\nWinX 메일 발송 테스트입니다.");
        return "✅ 텍스트 메일 발송 완료 → " + to;
    }

    /** GET /test/mail/notification?to=your@email.com */
    @GetMapping("/notification")
    public String sendNotification(@RequestParam String to) throws MessagingException {
        NotificationMailDto dto = NotificationMailDto.builder()
                .recipientName("테스트 수신자")
                .title("알림 템플릿 테스트")
                .message("WinX 알림 템플릿이 정상적으로 렌더링되었습니다.")
                .actionUrl("http://localhost:3000")
                // actionLabel, bodyIntro, footer 필드는 @Builder.Default 기본값 사용
                .build();

        mailService.sendTemplateMail(to, "[WinX] 알림 템플릿 테스트", NotificationMailDto.TEMPLATE, dto);
        return "✅ 알림 템플릿 메일 발송 완료 → " + to;
    }

    /** GET /test/mail/approval?to=your@email.com */
    @GetMapping("/approval")
    public String sendApproval(@RequestParam String to) throws MessagingException {
        ApprovalRequestMailDto dto = ApprovalRequestMailDto.builder()
                .approverName("김결재")
                .requesterName("홍길동")
                .measureTitle("[테스트] 2026 원가절감 과제")
                .requestDate("2026-02-26 10:42")
                .approvalUrl("http://localhost:3000/approval/1")
                // headerTitle, headerSubtitle, sectionLabel, label*, infoText,
                // actionLabel, actionHint, footer 필드는 @Builder.Default 기본값 사용
                .build();

        mailService.sendTemplateMail(to, "[WinX] 결재 요청 템플릿 테스트", ApprovalRequestMailDto.TEMPLATE, dto);
        return "✅ 결재 요청 템플릿 메일 발송 완료 → " + to;
    }
}
