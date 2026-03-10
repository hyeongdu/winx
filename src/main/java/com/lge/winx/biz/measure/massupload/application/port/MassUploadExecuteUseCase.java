package com.lge.winx.biz.measure.massupload.application.port;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadResponseDto;
import org.springframework.web.multipart.MultipartFile;

/**
 * Mass Upload 실행 UseCase.
 * <p>스펙 3 처리 흐름: 파싱 → Map 구성 → 검증 → 적용(성공 건만) → 응답 JSON 생성 → mass_upload.response 저장 → 동일 JSON 반환.</p>
 */
public interface MassUploadExecuteUseCase {

    /**
     * 엑셀 업로드 실행.
     *
     * @param file       업로드 파일 (Excel)
     * @param businessId node_business_id
     * @return 스펙 6.1 응답 (mass_upload.response에 저장한 것과 동일)
     */
    MassUploadResponseDto execute(MultipartFile file, Long businessId);
}
