package com.lge.winx.biz.lookup.api;

import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureAccountRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureCustomizedRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureFrequencyRequest;
import com.lge.winx.biz.lookup.api.dto.management.CreateMeasureTypeRequest;
import com.lge.winx.biz.lookup.api.dto.management.LookupCommandResponse;
import com.lge.winx.biz.lookup.api.dto.management.UpdateLookupBusinessRequest;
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
import com.lge.winx.biz.lookup.application.port.MeasureAccountBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureAccountCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureAccountUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyBusinessUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyCreateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyUpdateUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureTypeBusinessUpdateUseCase;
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
 *
 * <p><b>공통</b> 등록 시 sortOrder 필수. 해당 sortOrder 이상인 기존 건은 +1 밀린 뒤 새 행 저장.
 * 수정은 name, nameEn(해당되는 경우), sortOrder, isActive만 가능.
 *
 * <p><b>Create</b> Measure Type/Frequency/Customized: 전부 동일. sortOrder 이상 +1 후 등록.
 * Measure Account: level 1이면 level 1만 밀고(기타 KPI 포함), level 2면 같은 부모 밑만 밀고 등록.
 *
 * <p><b>Update</b> Measure Type/Frequency/Customized: sortOrder 변경 시 해당 값 이상인 건 제외하고 +1, 저장 후 전체 1..n 재부여.
 * Measure Account: level 1은 level 1만 밀고 저장 후 level 1 전체 1..n 재부여(기타 KPI=맨 뒤). level 2는 같은 부모만 밀고 저장 후 해당 부모 밑 1..n 재부여.
 *
 * <p>(1) 전사업 코드 관리 페이지/수정/등록: 아래 API로 구현되어 있음. 추가 수정 없음.
 * <p>TODO (2) 사업별 코드 관리 페이지/수정/등록: 사업별 목록·is_active 수정 API 및 화면 추가 필요.
 *    가이드: docs/LOOKUP_BUSINESS_ACTIVATION_GUIDE.md (구현 방향, 엔티티, 시퀀스, 다른 서비스 호출 방법·Fallback 기준)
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
    private final MeasureTypeBusinessUpdateUseCase measureTypeBusinessUpdateUseCase;
    private final MeasureFrequencyBusinessUpdateUseCase measureFrequencyBusinessUpdateUseCase;
    private final MeasureCustomizedBusinessUpdateUseCase measureCustomizedBusinessUpdateUseCase;
    private final MeasureAccountBusinessUpdateUseCase measureAccountBusinessUpdateUseCase;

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

    @Operation(summary = "Measure Type 수정", description = "name, nameEn, sortOrder, isActive만 수정. sortOrder 변경 시 해당 값 이상인 건 뒤로 밀고, 저장 후 전체 1..n 재부여.")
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

    @Operation(summary = "Measure Frequency 수정", description = "name, nameEn, sortOrder, isActive만 수정. sortOrder 변경 시 해당 값 이상인 건 뒤로 밀고, 저장 후 전체 1..n 재부여.")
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

    @Operation(summary = "Measure Customized 수정", description = "name, sortOrder, isActive만 수정. sortOrder 변경 시 해당 값 이상인 건 뒤로 밀고, 저장 후 전체 1..n 재부여.")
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

    @Operation(summary = "Measure Account 등록", description = "코드 AC0001 형식 자동 생성. level 1(부모)/2(자식), 자식이면 parentCode 필수. sortOrder 그대로 사용하고, level 1은 level 1만·level 2는 같은 부모만 밀어서 자리 확보. 기타 KPI(AC0000)는 level 1 중 맨 뒤 유지.")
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

    @Operation(summary = "Measure Account 수정", description = "name, nameEn, sortOrder, isActive만 수정. sortOrder는 1 이상만 허용(0 불가). level 1은 level 1만 밀고 수정 후 1..n 재부여(Not Applicable=1번, 기타 KPI=맨 뒤). level 2는 같은 부모만 밀고 수정 후 해당 부모 밑 1..n 재부여. AC0001(Not Applicable) 및 그 자식, AC0000/AC0146(기타 KPI)은 sortOrder 변경 불가.")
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

    @Operation(summary = "Measure Type 사업별 활성 여부 수정", description = "특정 사업에 대한 Measure Type의 활성 여부만 수정. 마스터 테이블은 수정하지 않고 measure_type_business 테이블에만 저장(upsert).")
    @PostMapping("/measure-type/{code}/business")
    public BaseResDto<LookupCommandResponse> updateMeasureTypeBusiness(
            @Parameter(description = "Measure Type 코드") @PathVariable String code,
            @Valid @RequestBody UpdateLookupBusinessRequest request) {
        measureTypeBusinessUpdateUseCase.updateMeasureTypeBusiness(code, request.getNodeBusinessId(), request.getIsActive());
        LookupCommandResponse response = LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Frequency 사업별 활성 여부 수정", description = "특정 사업에 대한 Measure Frequency의 활성 여부만 수정. 마스터 테이블은 수정하지 않고 measure_frequency_business 테이블에만 저장(upsert).")
    @PostMapping("/measure-frequency/{code}/business")
    public BaseResDto<LookupCommandResponse> updateMeasureFrequencyBusiness(
            @Parameter(description = "Measure Frequency 코드") @PathVariable String code,
            @Valid @RequestBody UpdateLookupBusinessRequest request) {
        measureFrequencyBusinessUpdateUseCase.updateMeasureFrequencyBusiness(code, request.getNodeBusinessId(), request.getIsActive());
        LookupCommandResponse response = LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Customized 사업별 활성 여부 수정", description = "특정 사업에 대한 Measure Customized의 활성 여부만 수정. 마스터 테이블은 수정하지 않고 measure_customized_business 테이블에만 저장(upsert).")
    @PostMapping("/measure-customized/{code}/business")
    public BaseResDto<LookupCommandResponse> updateMeasureCustomizedBusiness(
            @Parameter(description = "Measure Customized 코드") @PathVariable String code,
            @Valid @RequestBody UpdateLookupBusinessRequest request) {
        measureCustomizedBusinessUpdateUseCase.updateMeasureCustomizedBusiness(code, request.getNodeBusinessId(), request.getIsActive());
        LookupCommandResponse response = LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }

    @Operation(summary = "Measure Account 사업별 활성 여부 수정", description = "특정 사업에 대한 Measure Account의 활성 여부만 수정. 마스터 테이블은 수정하지 않고 measure_account_business 테이블에만 저장(upsert).")
    @PostMapping("/measure-account/{code}/business")
    public BaseResDto<LookupCommandResponse> updateMeasureAccountBusiness(
            @Parameter(description = "Measure Account 코드") @PathVariable String code,
            @Valid @RequestBody UpdateLookupBusinessRequest request) {
        measureAccountBusinessUpdateUseCase.updateMeasureAccountBusiness(code, request.getNodeBusinessId(), request.getIsActive());
        LookupCommandResponse response = LookupCommandResponse.builder().code(code).isSuccess(true).build();
        return BaseResDto.success(response);
    }
}
