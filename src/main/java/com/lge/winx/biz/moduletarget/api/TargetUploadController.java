package com.lge.winx.biz.moduletarget.api;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadCreateRequest;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadUpdateRequest;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadCommandUseCase;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Target Upload", description = "Target Upload 조회/수정 API")
@RestController
@RequestMapping("/v2/target-upload")
@RequiredArgsConstructor
@Validated
public class TargetUploadController {

    private final TargetUploadQueryUseCase targetUploadQueryUseCase;
    private final TargetUploadCommandUseCase targetUploadCommandUseCase;

    @Operation(
            summary = "Target Upload 목록 조회",
            description = "module/year 조건으로 module_target 목록을 조회합니다. 페이징은 적용하지 않습니다.")
    @GetMapping
    public BaseResDto<List<TargetUploadItemResponse>> getTargetUploadList(
            @ParameterObject @Valid TargetUploadSearchRequest request) {
        return BaseResDto.success(targetUploadQueryUseCase.getTargetUploadList(request));
    }

    @Operation(
            summary = "Target Upload 엑셀용 조회",
            description = "module/startYear/endYear 조건으로 module_target 목록을 조회합니다. FE에서 엑셀 생성에 사용합니다.")
    @GetMapping("/excel")
    public BaseResDto<List<TargetUploadItemResponse>> getTargetUploadExcel(
            @ParameterObject @Valid TargetUploadSearchRequest request) {
        return BaseResDto.success(targetUploadQueryUseCase.getTargetUploadExcel(request));
    }

    @Operation(
            summary = "Target Upload 상세 조회",
            description = "선택한 targetId의 상세 정보를 조회합니다.")
    @GetMapping("/{targetId}")
    public BaseResDto<TargetUploadItemResponse> getTargetUploadDetail(
            @Parameter(description = "Business ID", example = "1")
            @NotNull @Positive @RequestParam Long businessId,
            @Parameter(description = "Target ID", example = "1")
            @NotNull @Positive @PathVariable Long targetId) {
        return BaseResDto.success(targetUploadQueryUseCase.getTargetUploadDetail(businessId, targetId));
    }

    @Operation(
            summary = "Target Upload 생성",
            description = "module/business/year 기준의 신규 target을 생성합니다. 월별 Target 및 연간 Target 합계는 음수값도 허용합니다.")
    @PostMapping
    public BaseResDto<Long> createTargetUpload(@Valid @RequestBody TargetUploadCreateRequest request) {
        return BaseResDto.success(targetUploadCommandUseCase.createTargetUpload(request));
    }

    @Operation(
            summary = "Target Upload 수정",
            description = "선택한 targetId의 target 값을 수정합니다. FE에서 전달한 값을 그대로 저장합니다. 월별 Target 및 연간 Target 합계는 음수값도 허용합니다.")
    @PutMapping("/{targetId}")
    public BaseResDto<Void> updateTargetUpload(
            @Parameter(description = "Target ID", example = "1")
            @NotNull @Positive @PathVariable Long targetId,
            @Valid @RequestBody TargetUploadUpdateRequest request) {
        targetUploadCommandUseCase.updateTargetUpload(targetId, request);
        return BaseResDto.success();
    }
}
