package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.BusinessUserAuthorityListQueryRequest;
import com.lge.winx.account.access.api.dto.BusinessUserSimpleResponse;
import com.lge.winx.account.access.api.dto.UserAuthorityExcelListItemResponse;
import com.lge.winx.account.access.api.dto.UserAuthorityListItemResponse;
import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.application.port.SystemUserAuthorityQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Business User Information", description = "사업별 User Information 조회 API")
@RestController
@RequestMapping("/v2/businesses/{businessId}/user-authorities")
@RequiredArgsConstructor
@Validated
public class BusinessUserAuthorityQueryController {

    private final SystemUserAuthorityQueryUseCase userAuthorityQueryUseCase;

    @Operation(
            summary = "사업별 User Information 목록 조회",
            description = "해당 사업의 User Information 목록 조회 API입니다. "
                    + "1 row = 1 사업-사용자 권한 기준으로 조회하며, path businessId 범위 내 활성 권한(USER_AUTHORITY.use_flag='Y')만 조회합니다. "
                    + "검색 조건은 userName, legalEntityName, departmentName, email, roleCode 이며, businessId는 path variable로 고정됩니다. "
                    + "정렬은 Pageable sort로 처리하며 허용 필드는 regDtm, userName, email, businessName, positionName, remarks 입니다. "
                    + "허용되지 않은 sort property는 적용하지 않으며, 정렬 미지정 시 기본 정렬은 regDtm 내림차순입니다. "
                    + "페이징은 page/size를 그대로 적용합니다.")
    @GetMapping
    public BaseResDto<Page<UserAuthorityListItemResponse>> getUserAuthorities(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull @Positive @PathVariable("businessId") Long businessId,
            @ParameterObject BusinessUserAuthorityListQueryRequest request,
            @ParameterObject @PageableDefault(size = 20, sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<UserAuthorityListItemDto> result =
                userAuthorityQueryUseCase.getBusinessUserAuthorities(businessId, toQuery(businessId, request), pageable);
        return BaseResDto.success(result.map(UserAuthorityListItemResponse::from));
    }

    @Operation(
            summary = "사업별 User Information 엑셀 다운로드용 목록 조회",
            description = "해당 사업의 User Information 엑셀 다운로드용 전체 목록 조회 API입니다. "
                    + "검색 조건과 정렬 규칙은 /v2/businesses/{businessId}/user-authorities 와 동일합니다. "
                    + "다만 페이징은 적용하지 않고, path businessId 범위 내 조건에 맞는 전체 목록을 반환합니다. "
                    + "정렬은 Pageable sort를 그대로 반영하며 허용 필드는 regDtm, userName, email, businessName, positionName, remarks 입니다. "
                    + "허용되지 않은 sort property는 적용하지 않으며, 정렬 미지정 시 기본 정렬은 regDtm 내림차순입니다. "
                    + "응답은 FE에서 그대로 엑셀 파일 생성에 사용할 수 있는 전체 리스트입니다.")
    @GetMapping("/excel")
    public BaseResDto<List<UserAuthorityExcelListItemResponse>> getUserAuthoritiesForExcel(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull @Positive @PathVariable("businessId") Long businessId,
            @ParameterObject BusinessUserAuthorityListQueryRequest request,
            @ParameterObject @PageableDefault(sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        List<UserAuthorityListItemDto> list =
                userAuthorityQueryUseCase.getBusinessUserAuthoritiesForExcel(businessId, toQuery(businessId, request), pageable);
        return BaseResDto.success(list.stream().map(UserAuthorityExcelListItemResponse::from).toList());
    }

    @Operation(
            summary = "사업별 사용자 간단 목록 조회",
            description = "해당 사업에 USER_AUTHORITY 이력이 있는 활성 사용자 목록을 id, name, positionName 형태로 조회합니다. "
                    + "USER_AUTHORITY.use_flag 와 AUTHORITY.use_flag 는 무시하고, User.isActive = true 인 사용자만 포함합니다. "
                    + "직위명은 User.position_code 기준으로 조회 후 lang 에 따라 국문/영문으로 조합합니다.")
    @GetMapping("/users")
    public BaseResDto<List<BusinessUserSimpleResponse>> getBusinessUsers(
            @Parameter(description = "사업 ID", example = "1")
            @NotNull @Positive @PathVariable("businessId") Long businessId,
            @Parameter(description = "언어 (ko: 국문 직위명, en: 영문 직위명)", example = "ko")
            @RequestParam(defaultValue = "ko") String lang
    ) {
        List<BusinessUserSimpleDto> result = userAuthorityQueryUseCase.findAllUsersByBusinessId(businessId, lang);
        return BaseResDto.success(result.stream().map(BusinessUserSimpleResponse::from).toList());
    }

    private UserAuthorityListQuery toQuery(Long businessId, BusinessUserAuthorityListQueryRequest request) {
        return new UserAuthorityListQuery(
                businessId,
                request.userName(),
                request.legalEntityName(),
                request.departmentName(),
                request.email(),
                request.roleCode());
    }
}

