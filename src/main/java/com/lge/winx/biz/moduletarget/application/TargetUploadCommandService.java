package com.lge.winx.biz.moduletarget.application;

import com.lge.winx.biz.moduletarget.api.dto.TargetUploadUpdateRequest;
import com.lge.winx.biz.moduletarget.application.port.TargetUploadCommandUseCase;
import com.lge.winx.biz.moduletarget.persistence.entity.ModuleTarget;
import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TargetUploadCommandService implements TargetUploadCommandUseCase {

    private final ModuleTargetCommandPort moduleTargetCommandPort;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#request.businessId(), 'TARGET_UPLOAD_EDIT')")
    public void updateTargetUpload(Long targetId, TargetUploadUpdateRequest request) {
        ModuleTarget target = moduleTargetCommandPort.findByIdAndBusinessId(targetId, request.businessId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MODULE_TARGET_NOT_FOUND, "targetId: " + targetId));

        target.updateForTargetUpload(
                request.currency().getCode(),
                request.annualTarget(),
                request.jan(),
                request.feb(),
                request.mar(),
                request.apr(),
                request.may(),
                request.jun(),
                request.jul(),
                request.aug(),
                request.sep(),
                request.oct(),
                request.nov(),
                request.dec(),
                ContextInfoUtil.getContextMemberNoToString(),
                AppClock.nowDateTime());

        moduleTargetCommandPort.save(target);
    }
}
