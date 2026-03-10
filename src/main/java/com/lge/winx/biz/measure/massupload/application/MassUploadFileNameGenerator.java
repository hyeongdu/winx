package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadConstants;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Mass Upload 이력 저장용 파일명 생성.
 * <p>형식: {@code 원본파일명_시각}. 시각은 {@link java.time.LocalDateTime#toString()}에서 콜론을 '-'로 치환하여 파일명에 사용.</p>
 */
@Component
public class MassUploadFileNameGenerator {

    /**
     * 저장용 파일명 생성. 원본명이 없거나 공백이면 상수 기본값 사용.
     *
     * @param originalFileName 클라이언트 업로드 파일명 (null 가능)
     * @param regDtm           등록 시각 (접미어로 사용)
     * @return 원본명_시각 형식 문자열 (중복 방지용)
     */
    public String generate(String originalFileName, LocalDateTime regDtm) {
        String base = (originalFileName != null && !originalFileName.isBlank())
                ? originalFileName
                : MassUploadConstants.DEFAULT_FILE_NAME;
        String suffix = regDtm.toString().replace(":", MassUploadConstants.COLON_REPLACEMENT);
        return base + MassUploadConstants.FILE_NAME_SEPARATOR + suffix;
    }
}
