package com.lge.winx.attachment.application.port.in;

import com.lge.winx.attachment.api.dto.response.AttachmentItemResponse;
import java.util.List;

public interface GetAttachmentUseCase {

    AttachmentItemResponse getById(Long id);

    List<AttachmentItemResponse> getByRef(Long refTableId, String attachTypeCode);
}
