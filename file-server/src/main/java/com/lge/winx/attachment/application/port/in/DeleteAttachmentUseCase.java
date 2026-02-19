package com.lge.winx.attachment.application.port.in;

public interface DeleteAttachmentUseCase {

    void delete(Long id, String requesterId, boolean admin);
}
