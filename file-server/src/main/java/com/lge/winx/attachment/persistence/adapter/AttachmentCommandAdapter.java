package com.lge.winx.attachment.persistence.adapter;

import com.lge.winx.attachment.application.port.out.AttachmentCommandPort;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.attachment.persistence.repository.AttachmentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AttachmentCommandAdapter implements AttachmentCommandPort {

    private final AttachmentJpaRepository attachmentJpaRepository;

    @Override
    public Attachment save(Attachment attachment) {
        return attachmentJpaRepository.save(attachment);
    }
}
