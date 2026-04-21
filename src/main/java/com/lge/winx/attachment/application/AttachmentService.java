package com.lge.winx.attachment.application;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.dto.GeneratedFileCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.persistence.repository.AttachmentRepository;
import com.lge.winx.attachment.storage.AttachmentStorage;
import com.lge.winx.attachment.storage.support.AttachmentFileNameGenerator;
import com.lge.winx.attachment.storage.support.AttachmentFileValidator;
import com.lge.winx.attachment.storage.support.AttachmentPathResolver;
import com.lge.winx.attachment.storage.support.GeneratedFileValidator;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
@Slf4j
@RequiredArgsConstructor
public class AttachmentService implements AttachmentCommandUseCase, AttachmentQueryUseCase {

    private final AttachmentRepository attachmentRepository;
    private final AttachmentStorage attachmentStorage;
    private final AttachmentFileValidator attachmentFileValidator;
    private final GeneratedFileValidator generatedFileValidator;
    private final AttachmentPathResolver attachmentPathResolver;
    private final AttachmentFileNameGenerator attachmentFileNameGenerator;

    @Override
    @Transactional
    public AttachmentMetadataDto saveUpload(AttachmentSaveCommand command, MultipartFile file) {
        return saveUploadInternal(command, file, false);
    }

    @Override
    @Transactional
    public AttachmentMetadataDto replaceActiveUpload(AttachmentSaveCommand command, MultipartFile file) {
        return saveUploadInternal(command, file, true);
    }

    @Override
    @Transactional
    public AttachmentMetadataDto saveGeneratedFile(GeneratedFileCommand command) {
        AttachmentTypeCode attachmentTypeCode = AttachmentTypeCode.fromCode(command.attachTypeCode());
        generatedFileValidator.validate(command, attachmentTypeCode);

        String originalFilename = command.originalFilename();
        String storedFilename = attachmentFileNameGenerator.generate(originalFilename);
        String relativePath = attachmentPathResolver.resolve(command.attachTypeCode(), storedFilename);

        try (InputStream inputStream = new ByteArrayInputStream(command.content())) {
            attachmentStorage.save(inputStream, relativePath);
            registerRollbackCleanup(relativePath);
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ETC_ERROR, "Failed to store generated attachment file");
        }

        return persistAttachment(
                command.attachTypeCode(),
                command.refId(),
                originalFilename,
                relativePath,
                command.regId(),
                false);
    }

    @Override
    @Transactional
    public void removeActive(String attachTypeCode, Long refId, String updId) {
        LocalDateTime now = AppClock.nowDateTime();
        attachmentRepository.findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(attachTypeCode, refId)
                .forEach(attachment -> {
                    attachment.setIsDeleted(true);
                    attachment.setUpdId(updId);
                    attachment.setUpdDtm(now);
                });
    }

    @Override
    @Transactional
    public void removeActiveExcluding(String attachTypeCode, Long refId, String updId, List<Long> excludeIds) {
        LocalDateTime now = AppClock.nowDateTime();
        attachmentRepository.findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(attachTypeCode, refId)
                .stream()
                .filter(attachment -> !excludeIds.contains(attachment.getId()))
                .forEach(attachment -> {
                    attachment.setIsDeleted(true);
                    attachment.setUpdId(updId);
                    attachment.setUpdDtm(now);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AttachmentMetadataDto> findActive(String attachTypeCode, Long refId) {
        return attachmentRepository
                .findFirstByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(attachTypeCode, refId)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttachmentMetadataDto> findAllActive(String attachTypeCode, Long refId) {
        return attachmentRepository
                .findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(attachTypeCode, refId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AttachmentMetadataDto> findActiveById(Long attachmentId) {
        return attachmentRepository.findByIdAndIsDeletedFalse(attachmentId)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> findActiveRefIds(String attachTypeCode, Collection<Long> refIds) {
        if (refIds == null || refIds.isEmpty()) {
            return Set.of();
        }
        return new LinkedHashSet<>(
                attachmentRepository.findActiveRefIdsByAttachTypeCodeAndRefIdIn(attachTypeCode, refIds));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] loadActiveBytes(String attachTypeCode, Long refId) {
        AttachmentMetadataDto metadata = findActive(attachTypeCode, refId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));
        return loadActiveBytes(metadata);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource loadActiveResource(String attachTypeCode, Long refId) {
        AttachmentMetadataDto metadata = findActive(attachTypeCode, refId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));
        return loadActiveResource(metadata);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource loadActiveResourceById(Long attachmentId) {
        AttachmentMetadataDto metadata = findActiveById(attachmentId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));
        return loadActiveResource(metadata);
    }

    private byte[] loadActiveBytes(AttachmentMetadataDto metadata) {
        if (metadata == null) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }

        Path resolvedPath = attachmentStorage.resolve(metadata.filePath());
        if (!Files.exists(resolvedPath) || !Files.isReadable(resolvedPath)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }

        try {
            return Files.readAllBytes(resolvedPath);
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_READ_FAILED);
        }
    }

    private Resource loadActiveResource(AttachmentMetadataDto metadata) {
        if (metadata == null) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }

        Path resolvedPath = attachmentStorage.resolve(metadata.filePath());
        PathResource resource = new PathResource(resolvedPath);
        if (!resource.exists() || !resource.isReadable()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }
        return resource;
    }

    private AttachmentMetadataDto saveUploadInternal(AttachmentSaveCommand command, MultipartFile file, boolean replaceActive) {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("upload");
        String extension = attachmentFileNameGenerator.extractExtension(originalFilename);
        attachmentFileValidator.validate(file, extension, AttachmentTypeCode.fromCode(command.attachTypeCode()));
        String storedFilename = attachmentFileNameGenerator.generate(originalFilename);
        String relativePath = attachmentPathResolver.resolve(command.attachTypeCode(), storedFilename);

        try (InputStream inputStream = file.getInputStream()) {
            attachmentStorage.save(inputStream, relativePath);
            registerRollbackCleanup(relativePath);
        } catch (IOException e) {
            log.error("Failed to store attachment file. relativePath={}", relativePath, e);
            throw new CustomApiException(BaseErrorCode.ETC_ERROR, "Failed to store attachment file");
        }

        return persistAttachment(
                command.attachTypeCode(),
                command.refId(),
                originalFilename,
                relativePath,
                command.regId(),
                replaceActive);
    }

    private AttachmentMetadataDto persistAttachment(
            String attachTypeCode,
            Long refId,
            String originalFilename,
            String relativePath,
            String regId,
            boolean replaceActive
    ) {
        Attachment attachment = new Attachment();
        attachment.setAttachTypeCode(attachTypeCode);
        attachment.setRefId(refId);
        attachment.setName(originalFilename);
        attachment.setFilePath(relativePath);
        attachment.setIsDeleted(false);
        attachment.setRegId(regId);
        attachment.setRegDtm(AppClock.nowDateTime());

        Attachment saved;
        try {
            saved = attachmentRepository.save(attachment);
        } catch (RuntimeException e) {
            attachmentStorage.deleteQuietly(relativePath);
            throw e;
        }

        if (replaceActive) {
            softDeleteOtherActiveAttachments(attachTypeCode, refId, saved.getId(), regId);
        }

        return toDto(saved);
    }

    private void softDeleteOtherActiveAttachments(String attachTypeCode, Long refId, Long savedAttachmentId, String updId) {
        LocalDateTime now = AppClock.nowDateTime();
        attachmentRepository.findByAttachTypeCodeAndRefIdAndIsDeletedFalseOrderByRegDtmDescIdDesc(attachTypeCode, refId)
                .stream()
                .filter(attachment -> !attachment.getId().equals(savedAttachmentId))
                .forEach(attachment -> {
                    attachment.setIsDeleted(true);
                    attachment.setUpdId(updId);
                    attachment.setUpdDtm(now);
                });
    }

    private void registerRollbackCleanup(String relativePath) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    attachmentStorage.deleteQuietly(relativePath);
                }
            }
        });
    }

    private AttachmentMetadataDto toDto(Attachment attachment) {
        return new AttachmentMetadataDto(
                attachment.getId(),
                attachment.getAttachTypeCode(),
                attachment.getRefId(),
                attachment.getName(),
                attachment.getFilePath());
    }
}
