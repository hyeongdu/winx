package com.lge.winx.common.mail;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 메일 발송 테스트 컨트롤러
 *
 * <p>
 * 로컬 환경({@code @Profile("local")})에서만 활성화됩니다.
 * 운영/개발 서버에는 절대 노출되지 않습니다.
 * </p>
 *
 * <h3>사전 준비</h3>
 * <ol>
 * <li>application-local.yml 에 메일 설정 입력 (또는 환경변수 MAIL_USERNAME, MAIL_PASSWORD
 * 설정)</li>
 * <li>Gmail 사용 시 앱 비밀번호 발급 필요 (구글 계정 → 보안 → 앱 비밀번호)</li>
 * </ol>
 *
 * <h3>테스트 API 목록</h3>
 * 
 * <pre>
 * GET /api/be/test/mail/simple        → 텍스트 메일 발송
 * GET /api/be/test/mail/notification  → 일반 알림 템플릿 메일 발송
 * GET /api/be/test/mail/approval      → 결재 요청 템플릿 메일 발송
 * </pre>
 */
@Profile("local")
@RestController
@RequiredArgsConstructor
@RequestMapping("/test/mail")
public class MailTestController {

    private final MailService mailService;

    /**
     * 단순 텍스트 메일 테스트
     * <p>
     * 예: GET /api/be/test/mail/simple?to=your@email.com
     * </p>
     */
    @GetMapping("/simple")
    public String sendSimple(@RequestParam String to) {
        mailService.sendSimpleMail(to, "[WinX] 텍스트 메일 테스트", "안녕하세요.\nWinX 메일 발송 테스트입니다.");
        return "✅ 텍스트 메일 발송 완료 → " + to;
    }

    /**
     * 일반 알림 템플릿 메일 테스트
     * <p>
     * 예: GET /api/be/test/mail/notification?to=your@email.com
     * </p>
     */
    @GetMapping("/notification")
    public String sendNotification(@RequestParam String to) throws MessagingException {
        Map<String, Object> vars = new HashMap<>();
        vars.put("recipientName", "테스트 수신자");
        vars.put("title", "알림 템플릿 테스트");
        vars.put("message", "WinX 알림 템플릿이 정상적으로 렌더링되었습니다.");
        vars.put("actionUrl", "http://localhost:3000");
        vars.put("actionLabel", "WinX 바로가기");

        mailService.sendTemplateMail(to, "[WinX] 알림 템플릿 테스트", "mail/notification", vars);
        return "✅ 알림 템플릿 메일 발송 완료 → " + to;
    }

    /**
     * 결재 요청 템플릿 메일 테스트
     * <p>
     * 예: GET /api/be/test/mail/approval?to=your@email.com
     * </p>
     */
    @GetMapping("/approval")
    public String sendApproval(@RequestParam String to) throws MessagingException {
        Map<String, Object> vars = new HashMap<>();
        vars.put("approverName", "김결재");
        vars.put("requesterName", "홍길동");
        vars.put("measureTitle", "[테스트] 2026 원가절감 과제");
        vars.put("requestDate", "2026-02-26 10:42");
        vars.put("approvalUrl", "http://localhost:3000/approval/1");

        mailService.sendTemplateMail(to, "[WinX] 결재 요청 템플릿 테스트", "mail/approval-request", vars);
        return "✅ 결재 요청 템플릿 메일 발송 완료 → " + to;
    }
}
