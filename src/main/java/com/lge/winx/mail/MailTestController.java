package com.lge.winx.mail;

import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.mail.application.port.SendTemplateMailUseCase;
import com.lge.winx.mail.dto.ApprovalMailDto;
import com.lge.winx.mail.dto.SubmissionDeadlineMailDto;
import com.lge.winx.mail.dto.SubmissionUnsubmittedMailDto;
import com.lge.winx.mail.enums.MailTemplate;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 메일 발송 테스트 컨트롤러 (로컬 전용)
 *
 * <p>
 * GET /test/mail/approval             → 승인 대기 문서
 * GET /test/mail/submission-unsubmitted → 월별 마감 미제출 알림
 * GET /test/mail/submission-deadline   → 월별 마감기간 도래 알림
 * </p>
 */
@Profile("local")
@RestController
@RequiredArgsConstructor
@RequestMapping("/test/mail")
public class MailTestController {

    private final SendTemplateMailUseCase sendTemplateMailUseCase;

    @GetMapping("/approval")
    public String sendApproval(@RequestParam String to) throws MessagingException {
        ApprovalMailDto data = ApprovalMailDto.builder()
                .approverName("김결재")
                .requesterName("홍길동")
                .requestType(ComApprovalTypeCode.AUTHORITY_TRANSFER)
                .measureTitle("[테스트] 2026 원가절감 과제")
                .requestDate("2026-02-26 10:42")
                .build();

        sendTemplateMailUseCase.send(to, MailTemplate.APPROVAL, data);
        return "✅ 승인 대기 문서 메일 발송 완료 → " + to;
    }

    @GetMapping("/submission-unsubmitted")
    public String sendSubmissionUnsubmitted(@RequestParam String to) throws MessagingException {
        SubmissionUnsubmittedMailDto data = SubmissionUnsubmittedMailDto.builder()
                .recipientName("테스트 담당자")
                .year(2026)
                .month(3)
                .measureTitle("2026 원가절감 과제")
                .build();

        sendTemplateMailUseCase.send(to, MailTemplate.SUBMISSION_UNSUBMITTED, data);
        return "✅ 월별 마감 미제출 알림 메일 발송 완료 → " + to;
    }

    @GetMapping("/submission-deadline")
    public String sendSubmissionDeadline(@RequestParam String to) throws MessagingException {
        SubmissionDeadlineMailDto data = SubmissionDeadlineMailDto.builder()
                .recipientName("테스트 담당자")
                .year(2026)
                .month(3)
                .daysLeft(5)
                .build();

        sendTemplateMailUseCase.send(to, MailTemplate.SUBMISSION_DEADLINE, data);
        return "✅ 월별 마감기간 도래 알림 메일 발송 완료 → " + to;
    }
}
