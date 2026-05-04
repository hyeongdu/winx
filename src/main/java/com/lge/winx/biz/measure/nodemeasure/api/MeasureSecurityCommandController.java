package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReleaseRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecuritySetupRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityReleaseUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecuritySetupUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
@Tag(name = "V2 Measure security command", description = "Measure 보안(열람) 설정·해제")
public class MeasureSecurityCommandController {

    private final MeasureSecuritySetupUseCase measureSecuritySetupUseCase;
    private final MeasureSecurityReleaseUseCase measureSecurityReleaseUseCase;

    @Operation(
            summary = "Measure 보안 설정",
            description = "다건 Measure에 is_secure=true 적용. readerIds가 비어 있으면 열람자 없이 보안만 설정. "
                    + "readerIds가 있으면 각 Measure별 기존 reader 행을 삭제한 뒤 요청 ID로 치환합니다.")
    @PostMapping("/security/setup")
    public BaseResDto<Boolean> setupSecurity(@Valid @RequestBody MeasureSecuritySetupRequest request) {
        measureSecuritySetupUseCase.setup(request);
        return BaseResDto.success(Boolean.TRUE);
    }

    @Operation(
            summary = "Measure 보안 해제",
            description = "보안(is_secure=true) Measure만 해제 가능. reader 삭제 후 is_secure=false 적용. 다건 시 전부 검증 후 처리합니다.")
    @PostMapping("/security/release")
    public BaseResDto<Boolean> releaseSecurity(@Valid @RequestBody MeasureSecurityReleaseRequest request) {
        measureSecurityReleaseUseCase.release(request);
        return BaseResDto.success(Boolean.TRUE);
    }
}
