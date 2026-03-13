package com.lge.winx.attachment.application;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.persistence.repository.AttachmentRepository;
import com.lge.winx.attachment.storage.AttachmentStorage;
import com.lge.winx.attachment.storage.support.AttachmentFileNameGenerator;
import com.lge.winx.attachment.storage.support.AttachmentFileValidator;
import com.lge.winx.attachment.storage.support.AttachmentPathResolver;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일의 저장/조회 공통 흐름을 담당한다.
 * 실제 파일은 스토리지에 저장하고, 메타데이터는 attachment 테이블에 저장한다.
 */
@Service
@RequiredArgsConstructor
public class AttachmentService implements AttachmentCommandUseCase, AttachmentQueryUseCase {

    private final AttachmentRepository attachmentRepository;
    private final AttachmentStorage attachmentStorage;
    private final AttachmentFileValidator attachmentFileValidator;
    private final AttachmentPathResolver attachmentPathResolver;
    private final AttachmentFileNameGenerator attachmentFileNameGenerator;

    @Override
    @Transactional
    public AttachmentMetadataDto saveNew(AttachmentSaveCommand command, MultipartFile file) {
        return save(command, file, false);
    }

    @Override
    @Transactional
    public AttachmentMetadataDto replaceActive(AttachmentSaveCommand command, MultipartFile file) {
        return save(command, file, true);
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
    public Set<Long> findActiveRefIds(String attachTypeCode, Collection<Long> refIds) {
        if (refIds == null || refIds.isEmpty()) {
            return Set.of();
        }
        // 목록 조회에서는 "현재 활성 첨부가 있는 refId인지"만 한 번에 확인한다.
        return new LinkedHashSet<>(
                attachmentRepository.findActiveRefIdsByAttachTypeCodeAndRefIdIn(attachTypeCode, refIds));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Resource> loadActiveResource(AttachmentMetadataDto metadata) {
        if (metadata == null) {
            return Optional.empty();
        }
        return Optional.of(new PathResource(attachmentStorage.resolve(metadata.filePath())));
    }

    private AttachmentMetadataDto save(AttachmentSaveCommand command, MultipartFile file, boolean replaceActive) {
        // 파일 검증 -> 저장 경로 생성 -> 실제 파일 저장 -> 메타데이터 저장 순서로 처리한다.
        String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("upload");
        String extension = attachmentFileNameGenerator.extractExtension(originalFilename);
        attachmentFileValidator.validate(file, extension, resolveAttachmentTypeCode(command.attachTypeCode()));
        String storedFilename = attachmentFileNameGenerator.generate(originalFilename);
        String relativePath = attachmentPathResolver.resolve(command.attachTypeCode(), storedFilename);

        try (InputStream inputStream = file.getInputStream()) {
            attachmentStorage.save(inputStream, relativePath);
            registerRollbackCleanup(relativePath);
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ETC_ERROR, "Failed to store attachment file");
        }

        Attachment attachment = new Attachment();
        attachment.setAttachTypeCode(command.attachTypeCode());
        attachment.setRefId(command.refId());
        attachment.setName(originalFilename);
        attachment.setFilePath(relativePath);
        attachment.setIsDeleted(false);
        attachment.setRegId(command.regId());
        attachment.setRegDtm(AppClock.nowDateTime());

        Attachment saved;
        try {
            saved = attachmentRepository.save(attachment);
        } catch (RuntimeException e) {
            // DB 저장이 실패하면 앞서 저장한 파일을 정리해 orphan 파일을 남기지 않는다.
            attachmentStorage.deleteQuietly(relativePath);
            throw e;
        }

        if (replaceActive) {
            // 교체 모드에서는 새 첨부 저장이 끝난 뒤 기존 활성 첨부를 soft delete 한다.
            softDeleteOtherActiveAttachments(command.attachTypeCode(), command.refId(), saved.getId(), command.regId());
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
        // 파일 저장 이후 비즈니스 트랜잭션이 롤백되면 저장한 파일도 함께 정리한다.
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

    private AttachmentTypeCode resolveAttachmentTypeCode(String attachTypeCode) {
        try {
            return AttachmentTypeCode.fromCode(attachTypeCode);
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unknown attachment type code");
        }
    }
}
