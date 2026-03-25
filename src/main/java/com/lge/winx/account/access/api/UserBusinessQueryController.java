package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.AccessibleMenuResponse;
import com.lge.winx.account.access.api.dto.UserBusinessAccessContextResponse;
import com.lge.winx.account.access.api.dto.UserBusinessContextResponse;
import com.lge.winx.account.access.api.dto.UserBusinessRoleResponse;
import com.lge.winx.account.access.application.dto.AccessibleMenuTreeDto;
import com.lge.winx.account.access.application.dto.UserBusinessAccessContextDto;
import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.AccessibleMenuQueryUseCase;
import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessContextQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Account Access", description = "사용자 사업 권한 조회 API")
@RestController
@RequestMapping("/v2/account/access")
@RequiredArgsConstructor
public class UserBusinessQueryController {

    private final AccessibleMenuQueryUseCase accessibleMenuQueryUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserBusinessContextQueryUseCase userBusinessContextQueryUseCase;
    private final CandidateQueryUseCase candidateQueryUseCase;

    @Operation(summary = "roleCode 조회", description = "현재 로그인 사용자의 businessId 기준 roleCode를 조회합니다.")
    @GetMapping("/role-code")
    public BaseResDto<UserBusinessRoleResponse> getRoleCode(
            @Parameter(description = "사용자 ID", example = "1") @RequestParam(required = false) Long userId,
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        Optional<String> roleCode = userBusinessRoleQueryUseCase.findRoleCode(currentUserId, businessId);
        return BaseResDto.success(new UserBusinessRoleResponse(roleCode.orElse(null)));
    }

    @Operation(summary = "로그인한 사용자의 사업 context 조회", description = "현재 로그인 사용자의 특정 사업 context를 조회합니다.")
    @GetMapping("/context")
    public BaseResDto<UserBusinessAccessContextResponse> getContext(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        UserBusinessAccessContextDto context = userBusinessContextQueryUseCase.getContext(userId, businessId);
        return BaseResDto.success(toResponse(context));
    }

    @Operation(summary = "Measure Owner 후보 조회", description = "businessId로 Measure Owner 후보 목록을 조회합니다.")
    @GetMapping("/measure-owner-candidates")
    public BaseResDto<List<UserBusinessContextResponse>> getMeasureOwnerCandidates(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId,
            @Parameter(description = "언어 (ko/en)", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        List<UserBusinessContextDto> candidates =
                candidateQueryUseCase.getCandidates(businessId, CandidateType.MEASURE_OWNER, lang);
        return BaseResDto.success(candidates.stream().map(this::toResponse).toList());
    }

    @Operation(summary = "확인자 후보 조회", description = "businessId로 확인자 후보 목록을 조회합니다.")
    @GetMapping("/approver-candidates")
    public BaseResDto<List<UserBusinessContextResponse>> getApproverCandidates(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId,
            @Parameter(description = "언어 (ko/en)", example = "ko") @RequestParam(defaultValue = "ko") String lang) {
        List<UserBusinessContextDto> candidates =
                candidateQueryUseCase.getCandidates(businessId, CandidateType.APPROVER, lang);
        return BaseResDto.success(candidates.stream().map(this::toResponse).toList());
    }

    @Operation(summary = "접근 가능한 메뉴 목록 조회", description = "현재 로그인 사용자의 businessId 기준 접근 가능한 메뉴 트리를 조회합니다.")
    @GetMapping("/menus")
    public BaseResDto<List<AccessibleMenuResponse>> getAccessibleMenus(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        List<AccessibleMenuTreeDto> menuTree = accessibleMenuQueryUseCase.getAccessibleMenuTree(userId, businessId);
        return BaseResDto.success(menuTree.stream().map(this::toResponse).toList());
    }

    private UserBusinessContextResponse toResponse(UserBusinessContextDto dto) {
        return new UserBusinessContextResponse(
                dto.getUserId(),
                dto.getUserName(),
                dto.getBusinessId(),
                dto.getBusinessName(),
                dto.getRoleCode(),
                dto.getRoleName(),
                dto.getDepartmentCode(),
                dto.getDepartmentName());
    }

    private UserBusinessAccessContextResponse toResponse(UserBusinessAccessContextDto dto) {
        return new UserBusinessAccessContextResponse(
                dto.getBusinessId(),
                dto.getBusinessName(),
                dto.getRoleCode(),
                dto.getRoleName());
    }

    private AccessibleMenuResponse toResponse(AccessibleMenuTreeDto dto) {
        AccessibleMenuResponse response = new AccessibleMenuResponse(
                dto.getCode(),
                dto.getName(),
                dto.getParentCode(),
                dto.getLevel());
        if (dto.getChildren() == null || dto.getChildren().isEmpty()) {
            return response;
        }
        response.setChildren(dto.getChildren().stream().map(this::toResponse).toList());
        return response;
    }
}
