package com.lge.winx.biz.biznodes.api;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateRequest;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.BusinessCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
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
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;

    @Operation(summary = "사업 카드 목록 조회", description = "로그인 사용자 기준으로 사업 카드 목록을 조회합니다.")
    @GetMapping
    public BaseResDto<List<BusinessCardResponse>> getBusinessCards() {
        return BaseResDto.success(businessCardQueryUseCase.getBusinessCards());
    }

    @Operation(summary = "사업 추가", description = "사업 정보와 선택 이미지로 사업을 생성하고 TEMP 경로를 함께 생성합니다.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResDto<BusinessCreateResponse> createBusiness(
            @Parameter(description = "사업 생성 요청 DTO")
            @Valid @RequestPart("request") BusinessCreateRequest request,
            @Parameter(description = "사업 카드 이미지")
            @RequestPart(value = "image", required = false) MultipartFile image) {
        BusinessCreateCommand command = new BusinessCreateCommand(
                request.getBusinessName(),
                request.getIsHidden());
        return BaseResDto.success(businessCreateUseCase.create(command, image));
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
        AttachmentMetadataDto attachment = attachmentQueryUseCase
                .findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND,
                        "Business card image not found. businessId=" + businessId));

        return attachmentQueryUseCase.loadActiveResource(attachment)
                .map(resource -> ResponseEntity.ok()
                        .contentType(resolveMediaType(attachment.filePath()))
                        .body(resource))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private MediaType resolveMediaType(String filePath) {
        return MediaTypeFactory.getMediaType(filePath).orElse(MediaType.APPLICATION_OCTET_STREAM);
    }
}
