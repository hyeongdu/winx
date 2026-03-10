package com.lge.winx.biz.measure.massupload.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import com.lge.winx.biz.measure.massupload.application.port.MassUploadResponseSerializer;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * {@link MassUploadResponseSerializer} 구현. Jackson ObjectMapper로 직렬화하며, 예외 시 상수 fallback 반환.
 */
@Component
@RequiredArgsConstructor
public class MassUploadResponseSerializerImpl implements MassUploadResponseSerializer {

    private final ObjectMapper objectMapper;

    @Override
    public String toJson(MassUploadResponseDto response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException e) {
            return MassUploadConstants.FALLBACK_JSON;
        }
    }
}
