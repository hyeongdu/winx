package com.lge.winx.biz.moduletarget.application;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadQueryUseCase;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort;
import com.lge.winx.biz.syslog.application.port.TargetUploadSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TargetUploadQueryService implements TargetUploadQueryUseCase {

    private final ModuleTargetQueryPort moduleTargetQueryPort;
    private final TargetUploadSystemLogUseCase targetUploadSystemLogUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId(), 'TARGET_UPLOAD_VIEW')")
    public List<TargetUploadItemResponse> getTargetUploadList(TargetUploadSearchRequest request) {
        return queryTargetUpload(request);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId(), 'TARGET_UPLOAD_EXCEL_DOWNLOAD')")
    public List<TargetUploadItemResponse> getTargetUploadExcel(TargetUploadSearchRequest request) {
        List<TargetUploadItemResponse> items = queryTargetUpload(request);
        targetUploadSystemLogUseCase.save(request.businessId(), SystemLogActionTypeCode.EXCEL_DOWNLOAD);
        return items;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'TARGET_UPLOAD_VIEW')")
    public TargetUploadItemResponse getTargetUploadDetail(Long businessId, Long targetId) {
        return moduleTargetQueryPort.findTargetUploadDetail(businessId, targetId)
                .map(TargetUploadItemResponse::from)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "targetId: " + targetId));
    }

    private List<TargetUploadItemResponse> queryTargetUpload(TargetUploadSearchRequest request) {
        return moduleTargetQueryPort.findTargetUploadList(
                        request.businessId(),
                        request.moduleId(),
                        request.startYear(),
                        request.endYear())
                .stream()
                .map(TargetUploadItemResponse::from)
                .toList();
    }
}
