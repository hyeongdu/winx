package com.lge.winx.attachment.storage.support;

import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.common.enums.FileTypeGroup;
import java.util.Optional;

public interface AttachmentContentValidator {

    boolean supports(FileTypeGroup group);

    // 확장자/요청 MIME이 아니라 실제 파일 헤더를 기준으로 파일 형식을 판별한다.
    Optional<FileTypeCode> detect(byte[] header, String originalFilename);
}
