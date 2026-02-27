package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingAutoReq;
import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingManualReq;
import com.lge.winx.biz.freezing.application.port.DeadlineSettingCommandUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/deadline-settings")
@RequiredArgsConstructor
@Tag(name = "Deadline Setting Command", description = "마감일정 설정 등록/수정 API")
public class DeadlineSettingCommandController {

    private final DeadlineSettingCommandUseCase deadlineSettingCommandUseCase;

    @Operation(summary = "자동 마감일정 등록", description = "매월 자동 마감일정을 등록합니다. 기존 활성화된 데이터는 모두 비활성화됩니다.")
    @PostMapping("/auto")
    public ResponseEntity<Void> registerAutoSetting(@Valid @RequestBody DeadlineSettingAutoReq req) {
        log.info("Request to register auto deadline setting: {}", req.getDeadlineDay());
        deadlineSettingCommandUseCase.saveAutomatic(req);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "수동 마감일정 등록", description = "특정 연/월에 해당하는 수동 마감일정을 등록합니다. 동일한 연/월의 활성화된 설정은 비활성화됩니다.")
    @PostMapping("/manual")
    public ResponseEntity<Void> registerManualSetting(@Valid @RequestBody DeadlineSettingManualReq req) {
        log.info("Request to register manual deadline setting for year: {}, month: {}", req.getYear(), req.getMonth());
        deadlineSettingCommandUseCase.saveManual(req);
        return ResponseEntity.ok().build();
    }
}
