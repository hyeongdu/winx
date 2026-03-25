package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.AuthorityCommandUseCase;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.attachment.application.dto.AttachmentSaveCommand;
import com.lge.winx.attachment.application.port.AttachmentCommandUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCreateResponse;
import com.lge.winx.biz.biznodes.application.dto.BusinessCreateCommand;
import com.lge.winx.biz.biznodes.application.port.BusinessCreateUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCreatePort;
import com.lge.winx.biz.syslog.application.port.BusinessCardCreateSystemLogUseCase;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessCreateService implements BusinessCreateUseCase {

    private static final String TEMP_NODE_NAME = "TEMP";

    private final BusinessCreatePort businessCreatePort;
    private final AuthorityCommandUseCase authorityCommandUseCase;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserExistenceUseCase userExistenceUseCase;
    private final AttachmentCommandUseCase attachmentCommandUseCase;
    private final BusinessCardCreateSystemLogUseCase businessCardCreateSystemLogUseCase;

    @Override
    public BusinessCreateResponse create(BusinessCreateCommand command, MultipartFile image) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }

        User user = userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_CREATE_USER_NOT_FOUND));
        validateCreatePermission(userId);

        String normalizedBusinessName = normalize(command.businessName());
        if (normalizedBusinessName.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        if (businessCreatePort.existsActiveBusinessByName(normalizedBusinessName)) {
            throw new CustomApiException(BaseErrorCode.BUSINESS_DUPLICATE_NAME);
        }

        LocalDateTime now = AppClock.nowDateTime();
        String actorId = String.valueOf(userId);
        String businessCode = businessCreatePort.getNextBusinessCode();

        NodeBusiness savedBusiness = businessCreatePort.saveBusiness(NodeBusiness.create(
                businessCode,
                normalizedBusinessName,
                Boolean.TRUE.equals(command.isHidden()),
                actorId,
                now));

        createTempPath(savedBusiness.getId(), actorId, now);
        createBusinessAuthorities(savedBusiness.getCode(), savedBusiness.getName(), actorId);

        String fileUrl = null;
        if (image != null && !image.isEmpty()) {
            attachmentCommandUseCase.saveUpload(new AttachmentSaveCommand(
                    AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                    savedBusiness.getId(),
                    actorId), image);
            fileUrl = buildBusinessImageUrl(savedBusiness.getId());
        }

        businessCardCreateSystemLogUseCase.save(savedBusiness.getId(), savedBusiness.getName());

        return new BusinessCreateResponse(
                savedBusiness.getId(),
                savedBusiness.getName(),
                savedBusiness.getIsHidden(),
                fileUrl,
                savedBusiness.getRegDtm());
    }

    private void validateCreatePermission(Long userId) {
        if (!userBusinessRoleQueryUseCase.isSystemAdmin(userId)) {
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }
    }

    private void createTempPath(Long businessId, String actorId, LocalDateTime now) {
        NodeModule module = businessCreatePort.saveModule(NodeModule.createTemp(TEMP_NODE_NAME, businessId, actorId, now));
        NodeWorkstream workstream = businessCreatePort.saveWorkstream(
                NodeWorkstream.createTemp(TEMP_NODE_NAME, businessId, module.getId(), actorId, now));
        NodeProject project = businessCreatePort.saveProject(
                NodeProject.createTemp(TEMP_NODE_NAME, businessId, workstream.getId(), actorId, now));
        businessCreatePort.saveInitiative(
                NodeInitiative.createTemp(TEMP_NODE_NAME, businessId, project.getId(), actorId, now));
    }

    private void createBusinessAuthorities(String businessCode, String businessName, String actorId) {
        authorityCommandUseCase.createBusinessAuthorities(businessCode, businessName, actorId);
    }

    private String buildBusinessImageUrl(Long businessId) {
        return BusinessImageUrls.of(businessId);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
