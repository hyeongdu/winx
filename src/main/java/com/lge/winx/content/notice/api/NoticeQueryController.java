package com.lge.winx.content.notice.api;

import brave.Request;
import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.content.notice.api.dto.NoticeDetailResponse;
import com.lge.winx.content.notice.api.dto.NoticeSummaryDto;
import com.lge.winx.content.notice.application.port.NoticeDetailUseCase;
import com.lge.winx.content.notice.application.port.NoticePageUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.List;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/notices")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
@Slf4j
public class NoticeQueryController {

    private final NoticePageUseCase noticePageUseCase;
    private final NoticeDetailUseCase noticeDetailUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;

    @GetMapping
    public BaseResDto<Page<NoticeSummaryDto>> getNotices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "regDtm,desc") String sort,
            @Parameter(description = "사업 ID", required = true) @RequestParam("businessId") Long businessId,
            @RequestParam(defaultValue = "ko") String lang,
            @Parameter(description = "검색어 (제목, 내용, 작성자)") @RequestParam(required = false) String keyword) {

        return BaseResDto.success(noticePageUseCase.getNoticesLegacy(page, size, sort, businessId, lang, keyword));
    }

    @GetMapping("/{noticeId}")
    public BaseResDto<NoticeDetailResponse> getNoticeDetail(@PathVariable Long noticeId) {
        return BaseResDto.success(noticeDetailUseCase.getNoticeDetail(noticeId));
    }

    @GetMapping("/{noticeId}/attachments/{attachmentId}")
    @Operation(summary = "공지사항 첨부파일 다운로드", description = "공지사항 첨부파일 단건 다운로드")
    public ResponseEntity<Resource> downloadAttachment(
            @Parameter(description = "공지사항 ID", required = true) @PathVariable Long noticeId,
            @Parameter(description = "첨부 ID", required = true) @PathVariable Long attachmentId) {
        AttachmentMetadataDto metadata = attachmentQueryUseCase.findActiveById(attachmentId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));

        if (!Objects.equals(metadata.refId(), noticeId)
                || !Objects.equals(metadata.attachTypeCode(), AttachmentTypeCode.NOTICE.getCode())) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }

        Resource resource = attachmentQueryUseCase.loadActiveResourceById(attachmentId);
        String encodedFilename = URLEncoder.encode(metadata.originalFilename(), StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(metadata.originalFilename()).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .header("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFilename)
                .body(resource);
    }

    @GetMapping("/dashboard")
    public BaseResDto<java.util.List<com.lge.winx.content.notice.api.dto.NoticeTopSummaryDto>> getTop3Notices(
            @RequestParam(required = false) Long businessId,
            @RequestParam(defaultValue = "ko") String lang) {

        log.info("getTop3Notices called with businessId: {}", businessId);
        return BaseResDto.success(noticePageUseCase.getTop3Notices(businessId, lang));
    }
}
