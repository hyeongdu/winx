package com.lge.winx.attachment.application.port.in;

import org.springframework.core.io.Resource;

public interface DownloadAttachmentUseCase {

    Resource download(Long id);
}
