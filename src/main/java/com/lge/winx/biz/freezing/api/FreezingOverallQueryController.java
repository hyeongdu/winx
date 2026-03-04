package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.res.FreezingOverallHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingOverallQueryUseCase;
import com.lge.winx.shared.paging.PageRes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Freezing Overall Query", description = "전 시스템 Freezing 설정 Query API (일시적 Block)")
@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/measure/freezing-overalls")
public class FreezingOverallQueryController {

    private final FreezingOverallQueryUseCase freezingOverallQueryUseCase;

    @Operation(summary = "전 시스템 Freezing 설정 이력 조회", description = "페이징 처리된 전 시스템 Freezing 설정 이력을 최신순으로 조회합니다.")
    @GetMapping
    public ResponseEntity<PageRes<List<FreezingOverallHistoryRes>>> getHistory(
            @org.springframework.data.web.PageableDefault(size = 10, page = 0) Pageable pageable,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        PageRes<List<FreezingOverallHistoryRes>> response = freezingOverallQueryUseCase.getHistory(pageable,
                nodeBusinessId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "현재 활성화된 전 시스템 Freezing 설정 조회", description = "가장 최근 적용된(활성화된) 전 시스템 Freezing 설정 단건을 리턴합니다.")
    @GetMapping("/current")
    public ResponseEntity<FreezingOverallHistoryRes> getCurrentFreezingOverall(
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        FreezingOverallHistoryRes response = freezingOverallQueryUseCase.getCurrent(nodeBusinessId);
        return ResponseEntity.ok(response);
    }
}
