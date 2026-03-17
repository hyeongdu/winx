package com.lge.winx.biz.biznodes.api;

import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.BusinessCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.BusinessUpdateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.config.multipart.FileUpload;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "V2 Businesses", description = "사업 카드 API")
@RestController
@RequestMapping("/v2/businesses")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
public class BusinessController {

    private final BusinessCardQueryUseCase businessCardQueryUseCase;
    private final BusinessCreateUseCase businessCreateUseCase;
    private final BusinessUpdateUseCase businessUpdateUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;

    @Operation(summary = "사업 카드 목록 조회", description = "로그인 사용자 기준으로 사업 카드 목록을 조회합니다.")
    @GetMapping
    public BaseResDto<List<BusinessCardResponse>> getBusinessCards() {
        return BaseResDto.success(businessCardQueryUseCase.getBusinessCards());
    }

    @Operation(summary = "사업 추가", description = "사업 정보와 선택 이미지로 사업을 생성하고 TEMP 경로를 함께 생성합니다.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResDto<BusinessCreateResponse> createBusiness(
            @RequestParam("businessName") @NotBlank @Size(max = 200) String businessName,
            @RequestParam("isHidden") @NotNull Boolean isHidden,
            @Parameter(description = "사업 카드 이미지")
            @FileUpload(value = "image") MultipartFile image) {
        BusinessCreateCommand command = new BusinessCreateCommand(
                businessName,
                isHidden);
        return BaseResDto.success(businessCreateUseCase.create(command, image));
    }

    @Operation(summary = "사업 카드 수정", description = "사업명, 표시 상태, 배경 이미지를 수정합니다.")
    @PutMapping(value = "/{businessId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public BaseResDto<BusinessUpdateResponse> updateBusiness(
            @Parameter(description = "사업 ID", example = "1") @PathVariable Long businessId,
            @RequestParam("businessName") @NotBlank @Size(max = 200) String businessName,
            @RequestParam("isHidden") @NotNull Boolean isHidden,
            @Parameter(description = "기존 배경 이미지 제거 여부. 삭제 버튼을 눌렀으면 true, 새 이미지를 선택했거나 이미지 변경이 없으면 false를 보냅니다. "
                    + "즉, 삭제 버튼 클릭 시 removeImage=true + image 없음, 새 이미지 선택 시 removeImage=false + image 첨부, "
                    + "이미지 변경이 없으면 removeImage=false + image 없음 규칙으로 사용합니다.")
            @RequestParam(value = "removeImage", defaultValue = "false") @NotNull Boolean removeImage,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        BusinessUpdateCommand command = new BusinessUpdateCommand(
                businessId,
                businessName,
                isHidden,
                removeImage);
        return BaseResDto.success(businessUpdateUseCase.update(command, image));
    }

    @Operation(summary = "사업별 TEMP 경로 조회", description = "사업 ID 기준 TEMP 경로 컨텍스트를 조회합니다.")
    @GetMapping("/{businessId}/temp-context")
    public BaseResDto<InitiativeContextDto> getTempContext(
            @Parameter(description = "사업 ID", example = "1") @PathVariable Long businessId) {
        return BaseResDto.success(tempInitiativeContextQueryUseCase.getTempContext(businessId));
    }

    @Operation(summary = "사업 카드 이미지 조회", description = "사업에 연결된 현재 활성 이미지를 반환합니다.")
    @GetMapping("/{businessId}/image")
    public ResponseEntity<Resource> getBusinessImage(
            @Parameter(description = "사업 ID", example = "1") @PathVariable Long businessId) {
        Resource resource = attachmentQueryUseCase.loadActiveResource(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                businessId);

        return ResponseEntity.ok()
                .contentType(resolveMediaType(resource.getFilename()))
                .body(resource);
    }

    private MediaType resolveMediaType(String filePath) {
        return MediaTypeFactory.getMediaType(filePath).orElse(MediaType.APPLICATION_OCTET_STREAM);
    }
}
