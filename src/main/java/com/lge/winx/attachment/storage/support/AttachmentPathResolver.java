package com.lge.winx.attachment.storage.support;

import org.springframework.stereotype.Component;

@Component
public class AttachmentPathResolver {

    public String resolve(String attachTypeCode, String storedFilename) {
        return String.format("%s/%s", attachTypeCode, storedFilename);
    }
}
