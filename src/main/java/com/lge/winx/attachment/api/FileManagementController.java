package com.lge.winx.attachment.api;

import com.lge.winx.attachment.api.dto.request.FileDeleteRequest;
import com.lge.winx.attachment.api.dto.response.FileInfoResponse;
import com.lge.winx.attachment.application.FileManagementService;
import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v2/files")
@RequiredArgsConstructor
@Tag(name = "File Management", description = "파일 저장/조회/다운로드/삭제 API")
public class FileManagementController {

    private final FileManagementService fileManagementService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "파일 다건 업로드")
    public BaseResDto<List<FileInfoResponse>> upload(
            @RequestParam Long refId,
            @RequestParam("files") List<MultipartFile> files
    ) {
        String userId = ContextInfoUtil.getContextMemberNoToString();
        return BaseResDto.success(fileManagementService.uploadFiles(refId, files, userId));
    }

    @GetMapping
    @Operation(summary = "파일 메타데이터 다건 조회")
    public BaseResDto<List<FileInfoResponse>> getFileInfos(
            @RequestParam Long refId
    ) {
        return BaseResDto.success(fileManagementService.getFileInfos(refId));
    }

    @GetMapping("/{attachmentId}/download")
    @Operation(summary = "파일 단건 다운로드")
    public ResponseEntity<Resource> download(@PathVariable Long attachmentId) {
        AttachmentMetadataDto metadata = fileManagementService.getFileMetadata(attachmentId);
        Resource resource = fileManagementService.downloadFile(attachmentId);

        MediaType contentType = MediaTypeFactory.getMediaType(metadata.originalFilename())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(metadata.originalFilename(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }

    @DeleteMapping
    @Operation(summary = "파일 다건 삭제 (soft-delete)")
    public BaseResDto<Void> deleteFiles(@Valid @RequestBody FileDeleteRequest request) {
        String userId = ContextInfoUtil.getContextMemberNoToString();
        fileManagementService.deleteFiles(request.getAttachmentIds(), userId);
        return BaseResDto.success();
    }
}
