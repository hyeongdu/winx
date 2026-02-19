package com.lge.winx.attachment.application.service;

import com.lge.winx.attachment.api.dto.response.AttachmentItemResponse;
import com.lge.winx.attachment.application.port.in.DeleteAttachmentUseCase;
import com.lge.winx.attachment.application.port.in.DownloadAttachmentUseCase;
import com.lge.winx.attachment.application.port.in.UploadAttachmentUseCase;
import com.lge.winx.attachment.application.port.out.AttachmentCommandPort;
import com.lge.winx.attachment.application.port.out.AttachmentQueryPort;
import com.lge.winx.attachment.application.port.out.FileStoragePort;
import com.lge.winx.attachment.domain.policy.AttachmentValidationPolicy;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.storage.support.FileNameGenerator;
import com.lge.winx.attachment.storage.support.FilePathResolver;
import com.lge.winx.fileserver.shared.code.BaseErrorCode;
import com.lge.winx.fileserver.shared.exception.CustomApiException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class AttachmentCommandService implements UploadAttachmentUseCase, DeleteAttachmentUseCase, DownloadAttachmentUseCase {

    private final AttachmentCommandPort attachmentCommandPort;
    private final AttachmentQueryPort attachmentQueryPort;
    private final FileStoragePort fileStoragePort;
    private final FileNameGenerator fileNameGenerator;
    private final FilePathResolver filePathResolver;
    private final AttachmentValidationPolicy attachmentValidationPolicy;

    @Override
    @Transactional
    public List<AttachmentItemResponse> upload(
            String attachTypeCode,
            Long refTableId,
            List<MultipartFile> files,
            String requesterId
    ) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        attachmentValidationPolicy.validateFileCount(files.size());

        List<AttachmentItemResponse> responses = new ArrayList<>();
        for (MultipartFile file : files) {
            String extension = fileNameGenerator.extractExtension(file.getOriginalFilename());
            attachmentValidationPolicy.validateExtension(extension);
            String storedFileName = fileNameGenerator.generateStoredFileName(extension);
            String relativeKey = filePathResolver.resolveRelativeKey(attachTypeCode, storedFileName);

            try {
                fileStoragePort.save(relativeKey, file);
            } catch (IOException e) {
                throw new CustomApiException(BaseErrorCode.ATTACHMENT_STORE_FAILED, "파일 저장에 실패했습니다.");
            }

            Attachment attachment = new Attachment();
            attachment.setAttachTypeCode(attachTypeCode);
            attachment.setRefTableId(refTableId);
            attachment.setName(file.getOriginalFilename());
            attachment.setUrl(relativeKey);
            attachment.setRegId(requesterId);
            attachment.setIsDeleted(false);

            Attachment saved = attachmentCommandPort.save(attachment);
            responses.add(toItem(saved));
        }
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public Resource download(Long id) {
        Attachment attachment = attachmentQueryPort.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_NOT_FOUND, "id: " + id));
        return fileStoragePort.loadAsResource(attachment.getUrl());
    }

    @Override
    @Transactional
    public void delete(Long id, String requesterId, boolean admin) {
        Attachment attachment = attachmentQueryPort.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_NOT_FOUND, "id: " + id));

        if (!admin && (attachment.getRegId() == null || !attachment.getRegId().equals(requesterId))) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FORBIDDEN, "첨부파일 삭제 권한이 없습니다.");
        }

        attachment.setIsDeleted(true);
        attachment.setUpdId(requesterId);
        attachment.setUpdDtm(LocalDateTime.now());
        attachmentCommandPort.save(attachment);
    }

    private AttachmentItemResponse toItem(Attachment attachment) {
        return AttachmentItemResponse.builder()
                .id(attachment.getId())
                .attachTypeCode(attachment.getAttachTypeCode())
                .refTableId(attachment.getRefTableId())
                .name(attachment.getName())
                .url(attachment.getUrl())
                .build();
    }
}
