package com.lge.winx.attachment.persistence.adapter;

import com.lge.winx.attachment.application.port.out.AttachmentQueryPort;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.persistence.repository.AttachmentJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AttachmentQueryAdapter implements AttachmentQueryPort {

    private final AttachmentJpaRepository attachmentJpaRepository;

    @Override
    public Optional<Attachment> findById(Long id) {
        return attachmentJpaRepository.findByIdAndIsDeletedFalse(id);
    }

    @Override
    public List<Attachment> findByRefTableIdAndAttachTypeCode(Long refTableId, String attachTypeCode) {
        return attachmentJpaRepository.findAllByRefTableIdAndAttachTypeCodeAndIsDeletedFalse(refTableId, attachTypeCode);
    }
}
