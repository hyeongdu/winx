package com.lge.winx.biz.moduletarget.application;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadItemResponse;
import com.lge.winx.biz.moduletarget.api.dto.TargetUploadSearchRequest;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadQueryUseCase;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort;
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

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId(), 'TARGET_UPLOAD_VIEW')")
    public List<TargetUploadItemResponse> getTargetUploadList(TargetUploadSearchRequest request) {
        return queryTargetUpload(request);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId(), 'TARGET_UPLOAD_EXCEL_DOWNLOAD')")
    public List<TargetUploadItemResponse> getTargetUploadExcel(TargetUploadSearchRequest request) {
        return queryTargetUpload(request);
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
