package com.lge.winx.biz.moduletarget.application.port;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import java.util.List;

public interface TargetUploadQueryUseCase {

    List<TargetUploadItemResponse> getTargetUploadList(TargetUploadSearchRequest request);

    List<TargetUploadItemResponse> getTargetUploadExcel(TargetUploadSearchRequest request);

    TargetUploadItemResponse getTargetUploadDetail(Long businessId, Long targetId);
}
