package com.lge.winx.attachment.application.port.out;

import com.lge.winx.attachment.persistence.entity.Attachment;
import java.util.List;
import java.util.Optional;

public interface AttachmentQueryPort {

    Optional<Attachment> findById(Long id);

    List<Attachment> findByRefTableIdAndAttachTypeCode(Long refTableId, String attachTypeCode);
}
