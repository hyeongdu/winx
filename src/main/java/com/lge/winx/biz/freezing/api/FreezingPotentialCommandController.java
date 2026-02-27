package com.lge.winx.biz.freezing.api;

import com.lge.winx.biz.freezing.api.dto.req.FreezingPotentialReq;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialCommandUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Freezing Potential Command", description = "마감 기준월 설정 Command API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/measure/freezing-potentials")
public class FreezingPotentialCommandController {

    private final FreezingPotentialCommandUseCase freezingPotentialUseCase;

    @Operation(summary = "마감 기준월 설정 등록 (단건)", description = "선택된 마감 기준월(year, month)을 신규 등록하며, 기존 활성화된 데이터는 모두 비활성화 처리됩니다.")
    @PostMapping
    public ResponseEntity<Void> createPotential(@Valid @RequestBody FreezingPotentialReq req) {
        freezingPotentialUseCase.save(req);
        return ResponseEntity.ok().build();
    }
}
