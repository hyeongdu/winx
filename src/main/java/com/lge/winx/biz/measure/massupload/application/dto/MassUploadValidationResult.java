package com.lge.winx.biz.measure.massupload.application.dto;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * Mass Upload 검증 결과.
 * <p>검증 통과 건(applied)과 실패 건(notApplied) 목록. 스펙 6.1 응답 생성 시 사용.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MassUploadValidationResult {

    /** 검증 통과 후 적용 대상 건 (시트·행·mappingCode·trackingId 등) */
    private List<MassUploadAppliedItemDto> appliedItems;

    /** 검증 실패 건 (시트·행·에러코드·메시지·조치안내 등) */
    private List<MassUploadNotAppliedItemDto> notAppliedItems;
}
