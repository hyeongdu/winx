package com.lge.winx.biz.moduletarget.api;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Target Upload", description = "Target Upload 조회 API")
@RestController
@RequestMapping("/v2/target-upload")
@RequiredArgsConstructor
@Validated
public class TargetUploadQueryController {

    private final TargetUploadQueryUseCase targetUploadQueryUseCase;

    @Operation(
            summary = "Target Upload 목록 조회",
            description = "module/startYear/endYear 조건으로 module_target 목록을 조회합니다. 페이징은 적용하지 않습니다.")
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
}
