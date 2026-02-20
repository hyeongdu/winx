package com.lge.winx.attachment.api;

import com.lge.winx.attachment.api.dto.response.AttachmentItemResponse;
import com.lge.winx.attachment.application.port.in.DeleteAttachmentUseCase;
import com.lge.winx.attachment.application.port.in.DownloadAttachmentUseCase;
import com.lge.winx.attachment.application.port.in.GetAttachmentUseCase;
import com.lge.winx.attachment.application.port.in.UploadAttachmentUseCase;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v1/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final UploadAttachmentUseCase uploadAttachmentUseCase;
    private final GetAttachmentUseCase getAttachmentUseCase;
    private final DownloadAttachmentUseCase downloadAttachmentUseCase;
    private final DeleteAttachmentUseCase deleteAttachmentUseCase;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload attachments")
    public List<AttachmentItemResponse> upload(
            @RequestParam String attachTypeCode,
            @RequestParam Long refTableId,
            @RequestParam("files") List<MultipartFile> files,
            @RequestHeader(name = "X-User-Id", defaultValue = "SYSTEM") String requesterId
    ) {
        return uploadAttachmentUseCase.upload(attachTypeCode, refTableId, files, requesterId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get attachment metadata by id")
    public AttachmentItemResponse getById(@PathVariable Long id) {
        return getAttachmentUseCase.getById(id);
    }

    @GetMapping
    @Operation(summary = "Get attachment metadata list by ref")
    public List<AttachmentItemResponse> getByRef(
            @RequestParam Long refTableId,
            @RequestParam String attachTypeCode
    ) {
        return getAttachmentUseCase.getByRef(refTableId, attachTypeCode);
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download attachment")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        AttachmentItemResponse meta = getAttachmentUseCase.getById(id);
        Resource resource = downloadAttachmentUseCase.download(id);
        MediaType contentType = MediaTypeFactory.getMediaType(meta.getName())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(meta.getName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(contentType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(resource);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft delete attachment")
    public void delete(
            @PathVariable Long id,
            @RequestHeader(name = "X-User-Id", defaultValue = "SYSTEM") String requesterId,
            @RequestHeader(name = "X-Admin", defaultValue = "false") boolean admin
    ) {
        deleteAttachmentUseCase.delete(id, requesterId, admin);
    }
}
