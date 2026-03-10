package com.lge.winx.biz.measure.massupload.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Mass Upload 업로드 결과")
public class MassUploadUploadResponse {

    @Schema(description = "mass_upload id")
    private Long massUploadId;

    @Schema(description = "저장된 파일명 (중복 방지용 가공)")
    private String fileName;
}
