package com.lge.winx.biz.measure.dashboard.api;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderResponse;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringMailCommandUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/dashboard/submission-monitoring")
@RequiredArgsConstructor
@Validated
@Tag(name = "V2 Submission Monitoring Command", description = "Submission Monitoring 메일 발송 API")
public class SubmissionMonitoringCommandController {

    private final SubmissionMonitoringMailCommandUseCase submissionMonitoringMailCommandUseCase;

    @PostMapping("/mail-reminders")
    @Operation(
            summary = "Submission Monitoring 제출 독촉 메일 일괄 발송",
            description = "Submission Monitoring 목록 화면에서 선택한 Measure를 대상으로 제출 독촉 메일을 발송합니다. "
                    + "요청의 nodeMeasureIds는 서버에서 중복 제거 후 처리하며 최대 100개까지 허용합니다. "
                    + "서버는 businessId 기준으로 발송 대상을 다시 조회하고, 현재 월 기준 이미 제출된 Measure는 최종 검증에서 제외합니다. "
                    + "또한 메일 독촉 발송 가능 시점이 아니면 요청 자체를 차단합니다. "
                    + "각 Measure마다 메일 1건씩 개별 발송하며, 같은 owner가 여러 Measure를 가져도 owner별 묶음 발송은 하지 않습니다. "
                    + "To는 해당 Measure의 owner 이메일, CC는 PMO / Module Leader / Module Controller 이메일을 사용합니다. "
                    + "CC 이메일은 null 제거, 빈값 제거, 중복 제거, owner 이메일과 동일한 주소 제거 후 발송합니다. "
                    + "부분 성공 응답을 반환하며, 메일 발송 실패 건은 해당 Measure만 제외 목록에 포함합니다. "
                    + "권한은 businessId 기준 SUBMISSION_MONITORING_SEND_MAIL 기능 권한으로 검증합니다.")
    public SubmissionMonitoringMailReminderResponse sendMailReminders(
            @Valid @RequestBody SubmissionMonitoringMailReminderRequest request) {
        return submissionMonitoringMailCommandUseCase.sendMailReminders(request);
    }
}
