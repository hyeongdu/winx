package com.lge.winx.biz.measure.massupload.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadUploadResponse;
import com.lge.winx.biz.measure.massupload.application.port.MassUploadUploadUseCase;
import com.lge.winx.biz.measure.massupload.persistence.entity.MassUpload;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadCommandPort;
import com.lge.winx.biz.syslog.application.port.MassUploadSystemLogUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadUploadService implements MassUploadUploadUseCase {

    private final MassUploadCommandPort massUploadCommandPort;
    private final MassUploadSystemLogUseCase massUploadSystemLogUseCase;
    private final ObjectMapper objectMapper;

    @Override
    public MassUploadUploadResponse upload(MultipartFile file, Long businessId) {
        String regId = ContextInfoUtil.getContextMemberNoToString();
        if (regId == null) {
            regId = "SYSTEM";
        }
        var regDtm = AppClock.nowDateTime();

        // 파일명: 원본 + 시각으로 중복 방지 (entity 주석 규칙)
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload";
        String fileName = originalName + "_" + regDtm.toString().replace(":", "-");

        // 1) 먼저 빈 response로 저장하여 id 확보
        MassUpload entity = MassUpload.of(businessId, fileName, "{}", regId, regDtm);
        MassUpload saved = massUploadCommandPort.save(entity);

        // 2) DB에 저장할 응답 JSON 생성 (return과 동일한 구조)
        MassUploadUploadResponse responseBody = MassUploadUploadResponse.builder()
                .massUploadId(saved.getId())
                .fileName(saved.getFileName())
                .build();
        String responseJson = toJson(responseBody);
        saved.setResponse(responseJson);
        massUploadCommandPort.save(saved);

        // 시스템 로그: Mass Upload 업로드
        massUploadSystemLogUseCase.save(businessId, originalName);

        // 3) API return = DB에 저장한 JSON과 동일한 객체
        return responseBody;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
