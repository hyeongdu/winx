package com.lge.winx.biz.lookup.api;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.application.port.MeasureAccountBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureAccountManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureCustomizedManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureFrequencyManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureTypeBusinessManagementQueryUseCase;
import com.lge.winx.biz.lookup.application.port.MeasureTypeManagementQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lookup 테이블 관리 페이지용 조회 API.
 * 모든 목록은 페이지네이션 필수. 검색 조건(키워드·활성여부) 옵션, 조건 없으면 전체 조회, 조건 조합 가능.
 *
 * <p>(1) 전사업 코드 관리 페이지/수정/등록: 아래 API로 구현되어 있음. 추가 수정 없음.
 * <p>TODO (2) 사업별 코드 관리 페이지/수정/등록: 사업별 목록·is active 수정 API 및 화면 추가 필요.
 */
@Tag(name = "V2 Lookup Code (관리)", description = "Lookup 테이블 관리 페이지용 조회 API (페이지네이션·검색)")
@RestController
@RequestMapping("/v2/lookup/management")
@RequiredArgsConstructor
public class LookUpCodeManagementQueryController {

    private final MeasureTypeManagementQueryUseCase measureTypeManagementQueryUseCase;
    private final MeasureFrequencyManagementQueryUseCase measureFrequencyManagementQueryUseCase;
    private final MeasureCustomizedManagementQueryUseCase measureCustomizedManagementQueryUseCase;
    private final MeasureAccountManagementQueryUseCase measureAccountManagementQueryUseCase;
    private final MeasureTypeBusinessManagementQueryUseCase measureTypeBusinessManagementQueryUseCase;
    private final MeasureFrequencyBusinessManagementQueryUseCase measureFrequencyBusinessManagementQueryUseCase;
    private final MeasureCustomizedBusinessManagementQueryUseCase measureCustomizedBusinessManagementQueryUseCase;
    private final MeasureAccountBusinessManagementQueryUseCase measureAccountBusinessManagementQueryUseCase;

    @Operation(summary = "Measure Type 관리 목록", description = "Measure Type(과제유형) 목록. 페이지네이션 필수. 키워드(한글명/영문명)·활성여부 옵션, 조건 없으면 전체 조회.")
    @GetMapping("/measure-type")
    public BaseResDto<Page<MeasureTypeManagementResponse>> getMeasureTypeForManagement(
            @Parameter(description = "키워드 (한글명/영문명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "페이징·정렬 (page, size, sort). 기본: size=20, sort=sortOrder,asc / isActive,asc")
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return BaseResDto.success(measureTypeManagementQueryUseCase.getMeasureTypeForManagement(managementListFilter(keyword, isActive), pageable));
    }

    @Operation(summary = "Measure Frequency 관리 목록", description = "Measure Frequency(빈도) 목록. 페이지네이션 필수. 키워드(한글명/영문명)·활성여부 옵션.")
    @GetMapping("/measure-frequency")
    public BaseResDto<Page<MeasureFrequencyManagementResponse>> getMeasureFrequencyForManagement(
            @Parameter(description = "키워드 (한글명/영문명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return BaseResDto.success(measureFrequencyManagementQueryUseCase.getMeasureFrequencyForManagement(managementListFilter(keyword, isActive), pageable));
    }

    @Operation(summary = "Measure Customized 관리 목록", description = "Measure Customized(특화구분) 목록. 페이지네이션 필수. 키워드(한글명)·활성여부 옵션.")
    @GetMapping("/measure-customized")
    public BaseResDto<Page<MeasureCustomizedManagementResponse>> getMeasureCustomizedForManagement(
            @Parameter(description = "키워드 (한글명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        return BaseResDto.success(measureCustomizedManagementQueryUseCase.getMeasureCustomizedForManagement(managementListFilter(keyword, isActive), pageable));
    }

    @Operation(summary = "Measure Account 관리 목록", description = "Measure Account(계정) 목록. 페이지네이션 필수. 키워드(영문명/한글명)·부모 Account·자식 Account·활성여부 옵션, 모든 조건 선택 사항.")
    @GetMapping("/measure-account")
    public BaseResDto<Page<MeasureAccountManagementResponse>> getMeasureAccountForManagement(
            @Parameter(description = "키워드 (영문명/한글명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "부모 Account 코드 (선택 시 해당 부모의 직계 자식만 조회, 옵션)") @RequestParam(required = false) String parentCode,
            @Parameter(description = "자식 Account 코드 (선택 시 해당 계정만 조회, 옵션)") @RequestParam(required = false) String childCode,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrderParentChild", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        MeasureAccountListFilter accountFilter = MeasureAccountListFilter.builder()
                .keyword(keyword)
                .parentCode(parentCode)
                .childCode(childCode)
                .isActive(isActive)
                .build();
        return BaseResDto.success(
                measureAccountManagementQueryUseCase.getMeasureAccountForManagement(accountFilter, pageable));
    }

    @Operation(summary = "Measure Type 사업별 관리 목록", description = "Measure Type(과제유형) 사업별 목록. nodeBusinessId 필수. 페이지네이션 필수. 키워드(한글명/영문명)·활성여부 옵션. Fallback 적용.")
    @GetMapping("/measure-type/business")
    public BaseResDto<Page<MeasureTypeManagementResponse>> getMeasureTypeForManagementByBusiness(
            @Parameter(description = "사업 ID", required = true) @RequestParam Long nodeBusinessId,
            @Parameter(description = "키워드 (한글명/영문명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "페이징·정렬 (page, size, sort). 기본: size=20, sort=sortOrder,asc / isActive,asc")
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        BusinessManagementListFilter filter = BusinessManagementListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .keyword(keyword)
                .isActive(isActive)
                .build();
        return BaseResDto.success(measureTypeBusinessManagementQueryUseCase.getMeasureTypeForManagementByBusiness(filter, pageable));
    }

    @Operation(summary = "Measure Frequency 사업별 관리 목록", description = "Measure Frequency(빈도) 사업별 목록. nodeBusinessId 필수. 페이지네이션 필수. 키워드(한글명/영문명)·활성여부 옵션. Fallback 적용.")
    @GetMapping("/measure-frequency/business")
    public BaseResDto<Page<MeasureFrequencyManagementResponse>> getMeasureFrequencyForManagementByBusiness(
            @Parameter(description = "사업 ID", required = true) @RequestParam Long nodeBusinessId,
            @Parameter(description = "키워드 (한글명/영문명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        BusinessManagementListFilter filter = BusinessManagementListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .keyword(keyword)
                .isActive(isActive)
                .build();
        return BaseResDto.success(measureFrequencyBusinessManagementQueryUseCase.getMeasureFrequencyForManagementByBusiness(filter, pageable));
    }

    @Operation(summary = "Measure Customized 사업별 관리 목록", description = "Measure Customized(특화구분) 사업별 목록. nodeBusinessId 필수. 페이지네이션 필수. 키워드(한글명)·활성여부 옵션. Fallback 적용.")
    @GetMapping("/measure-customized/business")
    public BaseResDto<Page<MeasureCustomizedManagementResponse>> getMeasureCustomizedForManagementByBusiness(
            @Parameter(description = "사업 ID", required = true) @RequestParam Long nodeBusinessId,
            @Parameter(description = "키워드 (한글명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrder", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        BusinessManagementListFilter filter = BusinessManagementListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .keyword(keyword)
                .isActive(isActive)
                .build();
        return BaseResDto.success(measureCustomizedBusinessManagementQueryUseCase.getMeasureCustomizedForManagementByBusiness(filter, pageable));
    }

    @Operation(summary = "Measure Account 사업별 관리 목록", description = "Measure Account(계정) 사업별 목록. nodeBusinessId 필수. 페이지네이션 필수. 키워드(영문명/한글명)·활성여부 옵션. Fallback 적용.")
    @GetMapping("/measure-account/business")
    public BaseResDto<Page<MeasureAccountManagementResponse>> getMeasureAccountForManagementByBusiness(
            @Parameter(description = "사업 ID", required = true) @RequestParam Long nodeBusinessId,
            @Parameter(description = "키워드 (영문명/한글명 검색, 옵션)") @RequestParam(required = false) String keyword,
            @Parameter(description = "부모 Account 코드 (선택 시 해당 부모의 직계 자식만 조회, 옵션)") @RequestParam(required = false) String parentCode,
            @Parameter(description = "자식 Account 코드 (선택 시 해당 계정만 조회, 옵션)") @RequestParam(required = false) String childCode,
            @Parameter(description = "활성 여부 (true/false, 미입력 시 전체)") @RequestParam(required = false) Boolean isActive,
            @ParameterObject @PageableDefault(size = 20, sort = {"sortOrderParentChild", "isActive"}, direction = Sort.Direction.ASC) Pageable pageable) {
        BusinessManagementListFilter filter = BusinessManagementListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .keyword(keyword)
                .parentCode(parentCode)
                .childCode(childCode)
                .isActive(isActive)
                .build();
        return BaseResDto.success(measureAccountBusinessManagementQueryUseCase.getMeasureAccountForManagementByBusiness(filter, pageable));
    }

    private static ManagementListFilter managementListFilter(String keyword, Boolean isActive) {
        return ManagementListFilter.builder().keyword(keyword).isActive(isActive).build();
    }
}
