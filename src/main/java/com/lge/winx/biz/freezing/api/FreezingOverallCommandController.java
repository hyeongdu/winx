package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallCreateReq;
import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallUpdateTimesReq;
import com.lge.winx.biz.freezing.application.port.FreezingOverallCommandUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Freezing Overall Command", description = "전 시스템 Freezing 설정 Command API (일시적 Block)")
@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/measure/freezing-overalls")
public class FreezingOverallCommandController {

    private final FreezingOverallCommandUseCase freezingOverallCommandUseCase;

    @Operation(summary = "전 시스템 Freezing 신규 등록")
    @PostMapping
    public ResponseEntity<Void> createFreezingOverall(@Valid @RequestBody FreezingOverallCreateReq req) {
        freezingOverallCommandUseCase.createFreezingOverall(req);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "전 시스템 Freezing 기간 수정")
    @PutMapping("/{id}/times")
    public ResponseEntity<Void> updateTimes(
            @PathVariable("id") Long id,
            @Valid @RequestBody FreezingOverallUpdateTimesReq req) {
        freezingOverallCommandUseCase.updateTimes(id, req);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "전 시스템 Freezing 임시해제 (일시정지)")
    @PatchMapping("/{id}/pause")
    public ResponseEntity<Void> pause(@PathVariable("id") Long id,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        freezingOverallCommandUseCase.pause(id, nodeBusinessId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "전 시스템 Freezing 재개")
    @PatchMapping("/{id}/resume")
    public ResponseEntity<Void> resume(@PathVariable("id") Long id,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        freezingOverallCommandUseCase.resume(id, nodeBusinessId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "전 시스템 Freezing 종료")
    @PatchMapping("/{id}/terminate")
    public ResponseEntity<Void> terminate(@PathVariable("id") Long id,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        freezingOverallCommandUseCase.terminate(id, nodeBusinessId);
        return ResponseEntity.ok().build();
    }
}
