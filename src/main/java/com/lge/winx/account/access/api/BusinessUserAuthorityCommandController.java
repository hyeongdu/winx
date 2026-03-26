package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.CreateUserAuthorityRequest;
import com.lge.winx.account.access.api.dto.UserAuthorityDetailResponse;
import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.application.port.UserAuthorityCommandUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Business User Information Command", description = "Business User Information 등록 API")
@RestController
@RequestMapping("/v2/businesses/{businessId}/user-authorities")
@RequiredArgsConstructor
@Validated
public class BusinessUserAuthorityCommandController {

    private final UserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Operation(
            summary = "User Information 등록",
            description = "지정한 사업에 사용자 권한을 등록하는 API입니다. "
                    + "동일 사업 + 동일 사용자에 대한 권한이 없으면 신규 생성하고, "
                    + "기존 비활성 권한 또는 기존 권한이 있으면 역할/비고를 갱신하며 활성 상태로 upsert 처리합니다. "
                    + "email의 @ 앞부분을 userCode로 사용하며, system_user가 없으면 IAM_USER/IAM_ORGANIZATION을 조회해 "
                    + "LGUser(USER), system_user, USER_AUTHORITY를 함께 생성합니다. "
                    + "권한 검증은 USER_INFORMATION_ADD 기능 권한 기준으로 처리합니다.")
    @PostMapping
    public BaseResDto<UserAuthorityDetailResponse> createUserAuthority(
            @PathVariable @Positive Long businessId,
            @Valid @RequestBody CreateUserAuthorityRequest request) {
        UserAuthorityDetailDto result = userAuthorityCommandUseCase.createUserAuthority(
                businessId,
                new CreateUserAuthorityCommand(request.email(), request.roleCode(), request.remarks()));
        return BaseResDto.success(UserAuthorityDetailResponse.from(result));
    }
}
