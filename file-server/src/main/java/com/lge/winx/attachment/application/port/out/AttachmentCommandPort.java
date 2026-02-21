package com.lge.winx.attachment.application.port.out;

import com.lge.winx.attachment.persistence.entity.Attachment;

public interface AttachmentCommandPort {

    Attachment save(Attachment attachment);
}
