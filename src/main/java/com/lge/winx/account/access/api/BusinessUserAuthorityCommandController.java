package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.CreateUserAuthorityRequest;
import com.lge.winx.account.access.api.dto.UserAuthorityDetailResponse;
import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import com.lge.winx.account.access.application.dto.CreateUserAuthorityCommand;
import com.lge.winx.account.access.application.dto.UserAuthorityDetailDto;
import com.lge.winx.account.access.application.port.SystemUserAuthorityCommandUseCase;
import com.lge.winx.config.multipart.FileUpload;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.lge.winx.account.access.api.dto.UpdateUserAuthorityRequest;
import com.lge.winx.account.access.application.dto.UpdateUserAuthorityCommand;

@Tag(name = "V2 Business User Information Command", description = "Business User Information 등록 API")
@RestController
@RequestMapping("/v2/businesses/{businessId}")
@RequiredArgsConstructor
@Validated
public class BusinessUserAuthorityCommandController {

    private final SystemUserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Operation(
            summary = "User Information 등록",
            description = "지정한 사업에 사용자 권한을 등록하는 API입니다. "
                    + "동일 사업 + 동일 사용자에 대해 이미 활성 권한(useFlag='Y')이 존재하면 에러(355)를 반환합니다. "
                    + "기존 비활성 권한(useFlag='N')이 있으면 역할/비고를 갱신하며 재활성화하고, 권한이 전혀 없으면 신규 생성합니다. "
                    + "email의 @ 앞부분을 userCode로 사용하며, system_user가 없으면 IAM_USER/IAM_ORGANIZATION을 조회해 "
                    + "LGUser(USER), system_user, USER_AUTHORITY를 함께 생성합니다. "
                    + "권한 검증은 USER_INFORMATION_ADD 기능 권한 기준으로 처리합니다.")
    @PostMapping("/user-authorities")
    public BaseResDto<UserAuthorityDetailResponse> createUserAuthority(
            @PathVariable @Positive Long businessId,
            @Valid @RequestBody CreateUserAuthorityRequest request) {
        UserAuthorityDetailDto result = userAuthorityCommandUseCase.createUserAuthority(
                businessId,
                new CreateUserAuthorityCommand(request.email(), request.roleCode(), request.remarks()));
        return BaseResDto.success(UserAuthorityDetailResponse.from(result));
    }

    @Operation(
            summary = "User Information 단건 수정",
            description = "지정한 사업의 특정 사용자 권한(역할, 비고)을 수정하는 API입니다. "
                    + "주어진 범위 내 활성 권한이 존재해야 수정할 수 있습니다. "
                    + "권한 검증은 USER_INFORMATION_EDIT 기능 권한 기준으로 처리합니다.")
    @PatchMapping("/users/{userId}/authority")
    public BaseResDto<UserAuthorityDetailResponse> updateUserAuthority(
            @PathVariable @Positive Long businessId,
            @PathVariable @Positive Long userId,
            @Valid @RequestBody UpdateUserAuthorityRequest request) {
        UserAuthorityDetailDto result = userAuthorityCommandUseCase.updateUserAuthority(
                businessId,
                userId,
                new UpdateUserAuthorityCommand(request.roleCode(), request.remarks(), request.secondaryEmail()));
        return BaseResDto.success(UserAuthorityDetailResponse.from(result));
    }

    @Operation(
            summary = "User Information 단건 삭제",
            description = "지정한 사업의 특정 사용자 권한을 (논리적) 삭제 처리하는 API입니다. "
                    + "권한 검증은 USER_INFORMATION_EDIT 기능 권한 기준으로 처리합니다.")
    @DeleteMapping("/users/{userId}/authority")
    public BaseResDto<Void> deleteUserAuthority(
            @PathVariable @Positive Long businessId,
            @PathVariable @Positive Long userId) {
        userAuthorityCommandUseCase.deleteUserAuthority(businessId, userId);
        return BaseResDto.success(null);
    }

    @Operation(
            summary = "Business User Information 엑셀 업로드",
            description = "지정한 사업 기준 User Information 엑셀 업로드 API입니다. "
                    + "엑셀 첫 번째 시트의 사업명, 이메일, 역할, 비고 컬럼을 읽어 row 단위로 처리합니다. "
                    + "사업명은 path businessId의 활성 사업명과 exact match 해야 하며, 일치하지 않으면 excludedRows에 누적됩니다. "
                    + "일치하는 row는 기존 단건 등록 로직을 그대로 재사용하며, 결과는 requested/eligible/processed/excluded 건수와 제외 row 목록으로 반환합니다. "
                    + "권한 검증은 USER_INFORMATION_EXCEL_UPLOAD 기능 권한 기준으로 처리합니다. "
                    + "파일 업로드는 multipart/form-data와 application/octet-stream을 모두 지원합니다.")
    @PostMapping(value = "/user-authorities/excel-upload",
            consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    public BaseResDto<UserAuthorityExcelUploadResponse> uploadExcel(
            @PathVariable @Positive Long businessId,
            @Parameter(description = "Excel 파일 (xlsx)", required = true) @FileUpload MultipartFile file
    ) {
        return BaseResDto.success(userAuthorityCommandUseCase.uploadBusinessUserAuthoritiesExcel(businessId, file));
    }
}
