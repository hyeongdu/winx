package com.lge.winx.attachment.application.service;

import com.lge.winx.attachment.api.dto.response.AttachmentItemResponse;
import com.lge.winx.attachment.application.port.in.GetAttachmentUseCase;
import com.lge.winx.attachment.application.port.out.AttachmentQueryPort;
import com.lge.winx.attachment.persistence.entity.Attachment;
import com.lge.winx.fileserver.shared.code.BaseErrorCode;
import com.lge.winx.fileserver.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AttachmentQueryService implements GetAttachmentUseCase {

    private final AttachmentQueryPort attachmentQueryPort;

    @Override
    @Transactional(readOnly = true)
    public AttachmentItemResponse getById(Long id) {
        Attachment attachment = attachmentQueryPort.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_NOT_FOUND, "id: " + id));
        return toItem(attachment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttachmentItemResponse> getByRef(Long refTableId, String attachTypeCode) {
        return attachmentQueryPort.findByRefTableIdAndAttachTypeCode(refTableId, attachTypeCode).stream()
                .map(this::toItem)
                .toList();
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
