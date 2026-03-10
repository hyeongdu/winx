package com.lge.winx.biz.measure.massupload.application.port;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;

/**
 * Mass Upload 응답 DTO를 JSON 문자열로 직렬화하는 Port.
 * <p>mass_upload.response 컬럼 저장용. 직렬화 실패 시 fallback 문자열 반환.</p>
 */
public interface MassUploadResponseSerializer {

    /**
     * 응답 DTO를 JSON 문자열로 변환.
     *
     * @param response 스펙 6.1 응답 DTO
     * @return JSON 문자열 (실패 시 상수 fallback)
     */
    String toJson(MassUploadResponseDto response);
}
