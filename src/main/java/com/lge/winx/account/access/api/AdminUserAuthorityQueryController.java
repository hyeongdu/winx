package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.AdminUserAuthorityListQueryRequest;
import com.lge.winx.account.access.api.dto.UserAuthorityExcelListItemResponse;
import com.lge.winx.account.access.api.dto.UserAuthorityListItemResponse;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.application.port.SystemUserAuthorityQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Admin User Information", description = "Admin User Information 조회 API")
@RestController
@RequestMapping("/v2/admin/user-authorities")
@RequiredArgsConstructor
@Validated
public class AdminUserAuthorityQueryController {

    private final SystemUserAuthorityQueryUseCase userAuthorityQueryUseCase;

    @Operation(
            summary = "Admin User Information 목록 조회",
            description = "시스템 관리자 전용 User Information 목록 조회 API입니다. "
                    + "1 row = 1 사업-사용자 권한 기준으로 조회하며, 활성 권한(USER_AUTHORITY.use_flag='Y')만 조회합니다. "
                    + "검색 조건은 businessId, userName, legalEntityName, departmentName, email, roleCode 입니다. "
                    + "businessId를 입력하지 않으면 전체 사업 대상 조회, 입력하면 해당 사업만 조회합니다. "
                    + "정렬은 Pageable sort로 처리하며 허용 필드는 regDtm, userName, email, businessName, positionName, remarks 입니다. "
                    + "허용되지 않은 sort property는 적용하지 않으며, 정렬 미지정 시 기본 정렬은 regDtm 내림차순입니다. "
                    + "페이징은 page/size를 그대로 적용합니다.")
    @GetMapping
    public BaseResDto<Page<UserAuthorityListItemResponse>> getUserAuthorities(
            @ParameterObject AdminUserAuthorityListQueryRequest request,
            @ParameterObject @PageableDefault(size = 20, sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<UserAuthorityListItemDto> result =
                userAuthorityQueryUseCase.getAdminUserAuthorities(toQuery(request), pageable);
        return BaseResDto.success(result.map(UserAuthorityListItemResponse::from));
    }

    @Operation(
            summary = "Admin User Information 엑셀 다운로드용 목록 조회",
            description = "시스템 관리자 전용 User Information 엑셀 다운로드용 전체 목록 조회 API입니다. "
                    + "검색 조건과 정렬 규칙은 /v2/admin/user-authorities 와 동일합니다. "
                    + "다만 페이징은 적용하지 않고, 조건에 맞는 전체 목록을 반환합니다. "
                    + "정렬은 Pageable sort를 그대로 반영하며 허용 필드는 regDtm, userName, email, businessName, positionName, remarks 입니다. "
                    + "허용되지 않은 sort property는 적용하지 않으며, 정렬 미지정 시 기본 정렬은 regDtm 내림차순입니다. "
                    + "응답은 FE에서 그대로 엑셀 파일 생성에 사용할 수 있는 전체 리스트입니다.")
    @GetMapping("/excel")
    public BaseResDto<List<UserAuthorityExcelListItemResponse>> getUserAuthoritiesForExcel(
            @ParameterObject AdminUserAuthorityListQueryRequest request,
            @ParameterObject @PageableDefault(sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        List<UserAuthorityListItemDto> list =
                userAuthorityQueryUseCase.getAdminUserAuthoritiesForExcel(toQuery(request), pageable);
        return BaseResDto.success(list.stream().map(UserAuthorityExcelListItemResponse::from).toList());
    }

    private UserAuthorityListQuery toQuery(AdminUserAuthorityListQueryRequest request) {
        return new UserAuthorityListQuery(
                request.businessId(),
                request.userName(),
                request.legalEntityName(),
                request.departmentName(),
                request.email(),
                request.roleCode());
    }
}

