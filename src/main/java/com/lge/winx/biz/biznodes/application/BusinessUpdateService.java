package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessUpdateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessUpdateCommand;
import com.lge.winx.biz.biznodes.application.port.BusinessUpdateUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessUpdatePort;
import com.lge.winx.biz.syslog.application.enums.businesscard.SysLogBusinessCardDetailCode;
import com.lge.winx.biz.syslog.application.port.BusinessCardUpdateSystemLogUseCase;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class BusinessUpdateService implements BusinessUpdateUseCase {

    private final BusinessUpdatePort businessUpdatePort;
    private final AuthorityCommandUseCase authorityCommandUseCase;
    private final AttachmentCommandUseCase attachmentCommandUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final BusinessCardUpdateSystemLogUseCase businessCardUpdateSystemLogUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId(), 'BUSINESS_CARD_EDIT')")
    public BusinessUpdateResponse update(BusinessUpdateCommand command, MultipartFile image) {
        String normalizedBusinessName = normalize(command.businessName());
        validateCommand(command, normalizedBusinessName, image);

        NodeBusiness business = getBusiness(command.businessId());
        List<SysLogBusinessCardDetailCode> changedDetails =
                resolveChangedDetails(command, image, business, normalizedBusinessName);
        if (changedDetails.isEmpty()) {
            return toResponse(business);
        }
        log.info("===> [BusinessUpdateService] detected business update changes. businessId={}, changedDetails={}",
                business.getId(), changedDetails);

        boolean nameChanged = changedDetails.contains(SysLogBusinessCardDetailCode.NAME);
        if (nameChanged) {
            validateDuplicateBusinessName(normalizedBusinessName, command.businessId());
        }

        String actorId = getActorId();
        business.updateBusinessCard(
                normalizedBusinessName,
                command.isHidden(),
                actorId,
                AppClock.nowDateTime());

        // 사업명이 변경된 경우 AUTHORITY의 사업명 표시 컬럼도 함께 동기화한다.
        if (nameChanged) {
            authorityCommandUseCase.updateBusinessAuthorities(business.getCode(), normalizedBusinessName, actorId);
        }

        // 이미지 제거, 교체, 유지 3가지 경우를 여기서만 분기한다.
        updateBusinessImage(command, image, business.getId(), actorId);
        saveBusinessCardUpdateLog(changedDetails, business);

        return toResponse(business);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateCommand(BusinessUpdateCommand command, String normalizedBusinessName, MultipartFile image) {
        if (command.businessId() == null
                || normalizedBusinessName.isBlank()
                || command.isHidden() == null
                || command.removeImage() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        if (Boolean.TRUE.equals(command.removeImage()) && image != null && !image.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private NodeBusiness getBusiness(Long businessId) {
        return businessUpdatePort.findActiveBusinessById(businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND));
    }

    private void validateDuplicateBusinessName(String businessName, Long businessId) {
        if (businessUpdatePort.existsActiveBusinessByNameAndIdNot(businessName, businessId)) {
            throw new CustomApiException(BaseErrorCode.BUSINESS_DUPLICATE_NAME);
        }
    }

    private String getActorId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return String.valueOf(userId);
    }

    private List<SysLogBusinessCardDetailCode> resolveChangedDetails(
            BusinessUpdateCommand command,
            MultipartFile image,
            NodeBusiness business,
            String normalizedBusinessName) {
        List<SysLogBusinessCardDetailCode> details = new ArrayList<>();
        if (!Objects.equals(business.getName(), normalizedBusinessName)) {
            details.add(SysLogBusinessCardDetailCode.NAME);
        }
        if (!Objects.equals(business.getIsHidden(), command.isHidden())) {
            details.add(SysLogBusinessCardDetailCode.DISPLAY_STATUS);
        }
        if (Boolean.TRUE.equals(command.removeImage()) || (image != null && !image.isEmpty())) {
            details.add(SysLogBusinessCardDetailCode.BG_IMAGE);
        }
        return details;
    }

    private void updateBusinessImage(BusinessUpdateCommand command, MultipartFile image, Long businessId, String actorId) {
        if (Boolean.TRUE.equals(command.removeImage())) {
            attachmentCommandUseCase.removeActive(
                    AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                    businessId,
                    actorId);
            return;
        }

        if (image == null || image.isEmpty()) {
            return;
        }

        attachmentCommandUseCase.replaceActiveUpload(
                new AttachmentSaveCommand(
                        AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                        businessId,
                        actorId),
                image);
    }

    private void saveBusinessCardUpdateLog(List<SysLogBusinessCardDetailCode> changedDetails, NodeBusiness business) {
        if (changedDetails.isEmpty()) {
            return;
        }
        businessCardUpdateSystemLogUseCase.save(changedDetails, business.getId(), business.getName());
    }

    private BusinessUpdateResponse toResponse(NodeBusiness business) {
        String imageUrl = attachmentQueryUseCase
                .findActive(AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(), business.getId())
                .map(attachment -> BusinessImageUrls.of(business.getId()))
                .orElse(null);

        return new BusinessUpdateResponse(
                business.getId(),
                business.getName(),
                business.getIsHidden(),
                imageUrl,
                business.getUpdDtm());
    }
}
