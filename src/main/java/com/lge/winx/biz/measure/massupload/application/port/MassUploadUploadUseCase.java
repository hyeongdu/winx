package com.lge.winx.biz.measure.massupload.application.port;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadUploadResponse;
import org.springframework.web.multipart.MultipartFile;

/** Mass Upload Excel 파일 업로드 UseCase. */
public interface MassUploadUploadUseCase {

    /**
     * Excel 파일 업로드: 이력 저장 및 시스템 로그 저장.
     *
     * @param file        업로드 파일 (Excel)
     * @param businessId  node_business_id
     * @return 저장된 이력 id 및 파일명
     */
    MassUploadUploadResponse upload(MultipartFile file, Long businessId);
}
