package com.lge.winx.biz.alarm.api;

import com.lge.winx.biz.alarm.api.dto.AlarmHeaderItemResponse;
import com.lge.winx.biz.alarm.api.dto.AlarmUnreadCountResponse;
import com.lge.winx.biz.alarm.application.dto.AlarmHeaderItem;
import com.lge.winx.biz.alarm.application.port.AlarmAllReadCommandUseCase;
import com.lge.winx.biz.alarm.application.port.AlarmSingleReadCommandUseCase;
import com.lge.winx.biz.alarm.application.port.AlarmUnreadCountQueryUseCase;
import com.lge.winx.biz.alarm.application.port.AlarmUnreadListQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/alarms")
@RequiredArgsConstructor
@Tag(name = "V2 Alarm Header", description = "헤더 알림 조회 및 읽음 처리 API")
public class AlarmHeaderController {

    private final AlarmUnreadCountQueryUseCase alarmUnreadCountQueryUseCase;
    private final AlarmUnreadListQueryUseCase alarmUnreadListQueryUseCase;
    private final AlarmSingleReadCommandUseCase alarmSingleReadCommandUseCase;
    private final AlarmAllReadCommandUseCase alarmAllReadCommandUseCase;

    @GetMapping("/unread-count")
    @Operation(summary = "읽지 않은 알림 개수 조회", description = "현재 로그인한 사용자·사업 기준으로 읽지 않은 알림 개수를 조회합니다.")
    public BaseResDto<AlarmUnreadCountResponse> getUnreadCount(
            @Parameter(description = "사업 ID", required = true) @RequestParam("businessId") Long businessId) {
        long count = alarmUnreadCountQueryUseCase.getMyUnreadCount(businessId);
        return BaseResDto.success(AlarmUnreadCountResponse.of(count));
    }

    @GetMapping("/unread")
    @Operation(
            summary = "읽지 않은 알림 목록 조회",
            description = "현재 로그인한 사용자·사업 기준으로 읽지 않은 알림 목록을 최신순으로 페이지네이션하여 조회합니다. lang으로 제목/메시지 언어를 선택합니다.")
    public BaseResDto<Page<AlarmHeaderItemResponse>> getUnreadAlarms(
            @Parameter(description = "사업 ID", required = true) @RequestParam("businessId") Long businessId,
            @PageableDefault(size = 10, sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable,
            @Parameter(description = "언어 (ko: 한글, en: 영문). title, message에 적용됨", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        Page<AlarmHeaderItem> page = alarmUnreadListQueryUseCase.getMyUnread(businessId, pageable, lang);
        Page<AlarmHeaderItemResponse> response = page.map(AlarmHeaderItemResponse::from);
        return BaseResDto.success(response);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "알림 한 건 읽음 처리", description = "알림 한 건을 읽음 처리합니다.")
    public BaseResDto<Object> markAsRead(@PathVariable("id") Long id) {
        alarmSingleReadCommandUseCase.markAsRead(id);
        return BaseResDto.success();
    }

    @PostMapping("/read-all")
    @Operation(summary = "알림 전체 읽음 처리", description = "현재 로그인한 사용자·사업 기준으로 해당 사업의 모든 알림을 읽음 처리합니다.")
    public BaseResDto<Object> markAllAsRead(
            @Parameter(description = "사업 ID", required = true) @RequestParam("businessId") Long businessId) {
        alarmAllReadCommandUseCase.markAllAsRead(businessId);
        return BaseResDto.success();
    }
}

