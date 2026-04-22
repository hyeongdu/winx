package com.lge.winx.account.access.api;

import com.lge.winx.account.access.api.dto.UserAuthorityExcelUploadResponse;
import com.lge.winx.account.access.application.port.SystemUserAuthorityCommandUseCase;
import com.lge.winx.config.multipart.FileUpload;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "V2 Admin User Information Command", description = "Admin User Information 등록/업로드 API")
@RestController
@RequestMapping("/v2/admin/user-authorities")
@RequiredArgsConstructor
public class AdminUserAuthorityCommandController {

    private final SystemUserAuthorityCommandUseCase userAuthorityCommandUseCase;

    @Operation(
            summary = "Admin User Information 엑셀 업로드",
            description = "시스템 관리자 전용 User Information 엑셀 업로드 API입니다. "
                    + "엑셀 첫 번째 시트의 사업명, 이메일, 역할, 비고 컬럼을 읽어 row 단위로 처리합니다. "
                    + "사업명은 활성 사업명과 exact match로 해석하며, 사업명 매핑 실패나 row 단위 등록 실패는 excludedRows에 누적됩니다. "
                    + "업로드 동작은 단건 등록 로직(활성 권한 존재 시 에러, 비활성 권한 존재 시 재활성화)을 그대로 재사용합니다. "
                    + "결과는 requested/eligible/processed/excluded 건수와 제외 row 목록으로 반환합니다. "
                    + "파일 업로드는 multipart/form-data와 application/octet-stream을 모두 지원합니다.")
    @PostMapping(value = "/excel-upload",
            consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    public BaseResDto<UserAuthorityExcelUploadResponse> uploadExcel(
            @Parameter(description = "Excel 파일 (xlsx)", required = true) @FileUpload MultipartFile file
    ) {
        return BaseResDto.success(userAuthorityCommandUseCase.uploadAdminUserAuthoritiesExcel(file));
    }
}
