package com.lge.winx.attachment.application;

import com.lge.winx.attachment.api.dto.response.FileInfoResponse;
import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.persistence.repository.AttachmentRepository;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileManagementService {

    private final AttachmentCommandUseCase attachmentCommandUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final AttachmentRepository attachmentRepository;

    @Transactional
    public List<FileInfoResponse> uploadFiles(Long refId, List<MultipartFile> files, String userId) {
        return files.stream()
                .map(file -> attachmentCommandUseCase.saveUpload(
                        new AttachmentSaveCommand(AttachmentTypeCode.ASSUMPTION_OF_MEASURE.getCode(), refId, userId), file))
                .map(FileInfoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FileInfoResponse> getFileInfos(Long refId) {
        return attachmentRepository.findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(
                        AttachmentTypeCode.ASSUMPTION_OF_MEASURE.getCode(), refId)
                .stream()
                .map(FileInfoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttachmentMetadataDto getFileMetadata(Long attachmentId) {
        return attachmentQueryUseCase.findActiveById(attachmentId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Resource downloadFile(Long attachmentId) {
        return attachmentQueryUseCase.loadActiveResourceById(attachmentId);
    }

    @Transactional
    public void deleteFiles(List<Long> attachmentIds, String userId) {
        List<Attachment> attachments = attachmentRepository.findAllById(attachmentIds);
        attachments.stream()
                .filter(a -> !a.getIsDeleted())
                .forEach(a -> {
                    a.setIsDeleted(true);
                    a.setUpdId(userId);
                    a.setUpdDtm(AppClock.nowDateTime());
                });
    }
}
