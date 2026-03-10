package com.lge.winx.biz.measure.massupload.api;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import com.lge.winx.biz.measure.massupload.application.port.MassUploadExecuteUseCase;
import com.lge.winx.config.multipart.FileUpload;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Mass Upload Excel 업로드 API.
 * <p>POST multipart file + nodeBusinessId → 파싱·검증·적용 후 스펙 6.1 응답을 mass_upload.response에 저장하고 동일 JSON을 data로 반환.</p>
 * <p>Swagger UI가 파일을 application/octet-stream으로 보내는 경우도 공통 Resolver에서 지원.</p>
 */
@RestController
@RequestMapping("/v2/measure/mass-upload")
@RequiredArgsConstructor
@Tag(name = "V2 Measure Mass Upload", description = "Measure Mass Upload Excel 업로드 (스펙: 파싱→검증→적용→응답 저장·반환)")
public class MassUploadCommandController {

    private final MassUploadExecuteUseCase massUploadExecuteUseCase;

    @Hidden
    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    @Operation(summary = "Excel 파일 업로드", description = "3시트(Measure/Task/Potential Upload) 파싱 후 검증·적용. 응답 JSON을 mass_upload.response에 저장하고 동일 JSON 반환. "
            + "multipart/form-data 또는 Swagger 사용 시 application/octet-stream(본문=파일, nodeBusinessId=쿼리) 지원.")
    public BaseResDto<MassUploadResponseDto> upload(
            @Parameter(description = "node_business_id", required = true) @RequestParam("nodeBusinessId") Long nodeBusinessId,
            @Parameter(description = "Excel 파일 (xlsx)", required = true) @FileUpload MultipartFile file
    ) {
        MassUploadResponseDto data = massUploadExecuteUseCase.execute(file, nodeBusinessId);
        return BaseResDto.success(data);
    }
}
