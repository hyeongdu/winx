package com.lge.winx.biz.moduletarget.application.port;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadUpdateRequest;

public interface TargetUploadCommandUseCase {

    void updateTargetUpload(Long targetId, TargetUploadUpdateRequest request);
}
