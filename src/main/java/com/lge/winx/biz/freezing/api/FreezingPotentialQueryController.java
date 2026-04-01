package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialCurrentQueryUseCase;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialHistoryQueryUseCase;
import com.lge.winx.shared.paging.PageRes;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Freezing Potential Query", description = "마감 기준월 조회 Query API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/measure/freezing-potentials")
public class FreezingPotentialQueryController {

    private final FreezingPotentialHistoryQueryUseCase freezingPotentialHistoryQueryUseCase;
    private final FreezingPotentialCurrentQueryUseCase freezingPotentialCurrentQueryUseCase;

    @Operation(summary = "마감 기준월 설정 이력 조회", description = "페이징 처리된 마감 기준월 설정 이력을 최신순으로 조회합니다.")
    @GetMapping
    public ResponseEntity<PageRes<List<FreezingPotentialHistoryRes>>> getHistory(
            @org.springframework.data.web.PageableDefault(size = 10, page = 0) Pageable pageable,
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        PageRes<List<FreezingPotentialHistoryRes>> response = freezingPotentialHistoryQueryUseCase.getHistory(
                pageable, nodeBusinessId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "현재 활성화된 마감 기준월 조회", description = "가장 최근 적용된(활성화된) 마감 기준월 단건을 리턴합니다.")
    @GetMapping("/current")
    public ResponseEntity<FreezingPotentialHistoryRes> getCurrentFreezingPotential(
            @org.springframework.web.bind.annotation.RequestParam("nodeBusinessId") Long nodeBusinessId) {
        FreezingPotentialHistoryRes response = freezingPotentialCurrentQueryUseCase.getCurrent(nodeBusinessId);
        return ResponseEntity.ok(response);
    }
}
