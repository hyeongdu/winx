package com.lge.winx.biz.moduletarget.application.port;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadCreateRequest;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadUpdateRequest;

public interface TargetUploadCommandUseCase {

    Long createTargetUpload(TargetUploadCreateRequest request);

    void updateTargetUpload(Long targetId, TargetUploadUpdateRequest request);
}
