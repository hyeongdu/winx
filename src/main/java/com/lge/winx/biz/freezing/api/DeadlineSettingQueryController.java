package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.res.DeadlineSettingHistoryRes;
import com.lge.winx.biz.freezing.application.port.DeadlineSettingQueryUseCase;
import com.lge.winx.shared.paging.PageRes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/measure/deadline-settings")
@RequiredArgsConstructor
@Tag(name = "Deadline Setting Query", description = "마감일정 설정 조회 API")
public class DeadlineSettingQueryController {

    private final DeadlineSettingQueryUseCase deadlineSettingQueryUseCase;

    @Operation(summary = "마감일정 설정 이력 조회", description = "등록된 마감일정들을 등록 최신순으로 페이징하여 조회합니다.")
    @GetMapping
    public ResponseEntity<PageRes<List<DeadlineSettingHistoryRes>>> getDeadlineSettingHistory(
            @PageableDefault(size = 10, page = 0) Pageable pageable,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        PageRes<List<DeadlineSettingHistoryRes>> res = deadlineSettingQueryUseCase.getHistory(pageable, nodeBusinessId);
        return ResponseEntity.ok(res);
    }

    @Operation(summary = "현재 활성화된 마감일정 조회", description = "가장 최근 적용된(활성화된) 마감일정 단건을 리턴합니다.")
    @GetMapping("/current")
    public ResponseEntity<DeadlineSettingHistoryRes> getCurrentDeadlineSetting(
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        DeadlineSettingHistoryRes res = deadlineSettingQueryUseCase.getCurrent(nodeBusinessId);
        return ResponseEntity.ok(res);
    }
}
