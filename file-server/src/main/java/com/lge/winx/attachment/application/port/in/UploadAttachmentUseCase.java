package com.lge.winx.attachment.application.port.in;

import com.lge.winx.attachment.api.dto.response.AttachmentItemResponse;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface UploadAttachmentUseCase {

    List<AttachmentItemResponse> upload(String attachTypeCode, Long refTableId, List<MultipartFile> files, String requesterId);
}
