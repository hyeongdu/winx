package com.lge.winx.biz.lookup.api;

import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureAccountRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureCustomizedRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureFrequencyRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureTypeRequest;
import com.lge.winx.biz.lookup.api.dto.management.LookupCommandResponse;
import com.lge.winx.biz.lookup.api.dto.management.UpdateMeasureAccountRequest;
import com.lge.winx.biz.lookup.api.dto.management.UpdateMeasureCustomizedRequest;
import com.lge.winx.biz.lookup.api.dto.management.UpdateMeasureFrequencyRequest;
import com.lge.winx.biz.lookup.api.dto.management.UpdateMeasureTypeRequest;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountCreateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountUpdateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedCreateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedUpdateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyCreateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyUpdateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureTypeCreateCommand;
import com.lge.winx.biz.lookup.application.dto.MeasureTypeUpdateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureAccountCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureAccountUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureTypeCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureTypeUpdateUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lookup 테이블 관리용 등록/수정 API.
 * 등록 시 sortOrder 필수, 해당 값 이상인 기존 건의 sortOrder는 +1 밀림.
 * 수정은 name, nameEn, sortOrder, isActive만 가능.
 */
@Tag(name = "V2 Lookup Code (관리) 등록/수정", description = "Lookup 테이블 등록·수정 API")
@RestController
@RequestMapping("/v2/lookup/management")
@RequiredArgsConstructor
public class LookUpCodeManagementCommandController {

    private final MeasureTypeCreateUseCase measureTypeCreateUseCase;
    private final MeasureTypeUpdateUseCase measureTypeUpdateUseCase;
    private final MeasureFrequencyCreateUseCase measureFrequencyCreateUseCase;
    private final MeasureFrequencyUpdateUseCase measureFrequencyUpdateUseCase;
    private final MeasureCustomizedCreateUseCase measureCustomizedCreateUseCase;
    private final MeasureCustomizedUpdateUseCase measureCustomizedUpdateUseCase;
    private final MeasureAccountCreateUseCase measureAccountCreateUseCase;
    private final MeasureAccountUpdateUseCase measureAccountUpdateUseCase;

    @Operation(summary = "Measure Type 등록", description = "sortOrder 필수. 해당 값 이상인 기존 건의 sortOrder는 +1 밀린 뒤 등록.")
    @PostMapping("/measure-type")
    public BaseResDto<LookupCommandResponse> createMeasureType(@Valid @RequestBody CreateMeasureTypeRequest request) {
        String code = measureTypeCreateUseCase.create(MeasureTypeCreateCommand.builder()
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response =LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Type 수정", description = "name, nameEn, sortOrder, isActive만 수정 가능. sortOrder 변경 시 해당 값 이상인 건은 뒤로 밀림.")
    @PostMapping("/measure-type/{code}")
    public BaseResDto<LookupCommandResponse> updateMeasureType(
            @Parameter(description = "Measure Type 코드") @PathVariable String code,
            @Valid @RequestBody UpdateMeasureTypeRequest request) {
        String updatedCode = measureTypeUpdateUseCase.update(code, MeasureTypeUpdateCommand.builder()
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response = LookupCommandResponse.builder().code(updatedCode).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Frequency 등록", description = "sortOrder 필수. 해당 값 이상인 기존 건의 sortOrder는 +1 밀린 뒤 등록.")
    @PostMapping("/measure-frequency")
    public BaseResDto<LookupCommandResponse> createMeasureFrequency(@Valid @RequestBody CreateMeasureFrequencyRequest request) {
        String code = measureFrequencyCreateUseCase.create(MeasureFrequencyCreateCommand.builder()
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response =  LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Frequency 수정", description = "name, nameEn, sortOrder, isActive만 수정 가능.")
    @PostMapping("/measure-frequency/{code}")
    public BaseResDto<LookupCommandResponse> updateMeasureFrequency(
            @Parameter(description = "Measure Frequency 코드") @PathVariable String code,
            @Valid @RequestBody UpdateMeasureFrequencyRequest request) {
        String updatedCode = measureFrequencyUpdateUseCase.update(code, MeasureFrequencyUpdateCommand.builder()
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response = LookupCommandResponse.builder().code(updatedCode).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Customized 등록", description = "sortOrder 필수. 해당 값 이상인 기존 건의 sortOrder는 +1 밀린 뒤 등록.")
    @PostMapping("/measure-customized")
    public BaseResDto<LookupCommandResponse> createMeasureCustomized(@Valid @RequestBody CreateMeasureCustomizedRequest request) {
        String code = measureCustomizedCreateUseCase.create(MeasureCustomizedCreateCommand.builder()
                .name(request.getName())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response =  LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Customized 수정", description = "name, sortOrder, isActive만 수정 가능.")
    @PostMapping("/measure-customized/{code}")
    public BaseResDto<LookupCommandResponse> updateMeasureCustomized(
            @Parameter(description = "Measure Customized 코드") @PathVariable String code,
            @Valid @RequestBody UpdateMeasureCustomizedRequest request) {
        String updatedCode = measureCustomizedUpdateUseCase.update(code, MeasureCustomizedUpdateCommand.builder()
                .name(request.getName())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());

        LookupCommandResponse response =  LookupCommandResponse.builder().code(updatedCode).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Account 등록", description = "코드는 AC0001 형식 자동 생성. level( depth), 자식인 경우 parentCode 필수. 기타 KPI(AC0000)보다 작은 sortOrder만 허용.")
    @PostMapping("/measure-account")
    public BaseResDto<LookupCommandResponse> createMeasureAccount(@Valid @RequestBody CreateMeasureAccountRequest request) {
        String code = measureAccountCreateUseCase.create(MeasureAccountCreateCommand.builder()
                .level(request.getLevel())
                .parentCode(request.getParentCode())
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isTotal(request.getIsTotal())
                .isDisplay(request.getIsDisplay())
                .isActive(request.getIsActive())
                .build());

        LookupCommandResponse response =  LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Account 수정", description = "name, nameEn, sortOrder, isActive만 수정 가능. AC0000(기타 KPI)은 코드·sortOrder 수정 불가.")
    @PostMapping("/measure-account/{code}")
    public BaseResDto<LookupCommandResponse> updateMeasureAccount(
            @Parameter(description = "Measure Account 코드") @PathVariable String code,
            @Valid @RequestBody UpdateMeasureAccountRequest request) {
        String updatedCode = measureAccountUpdateUseCase.update(code, MeasureAccountUpdateCommand.builder()
                .name(request.getName())
                .nameEn(request.getNameEn())
                .sortOrder(request.getSortOrder())
                .isActive(request.getIsActive())
                .build());
        LookupCommandResponse response =  LookupCommandResponse.builder().code(updatedCode).isSuccess(true).build();

        return BaseResDto.success(response);
    }
}
