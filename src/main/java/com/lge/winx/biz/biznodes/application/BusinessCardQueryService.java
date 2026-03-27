package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.biznodes.support.BusinessImageUrls;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessCardQueryService implements BusinessCardQueryUseCase {

    private static final long GUEST_USER_ID = 0L;

    private final BusinessCardQueryPort businessCardQueryPort;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserExistenceUseCase userExistenceUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;

    @Override
    public List<BusinessCardResponse> getBusinessCards() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }

        boolean isGuest = userId == GUEST_USER_ID;
        boolean isAdmin = false;
        Map<Long, UserBusinessRoleDto> userBusinessRoleMap = java.util.Collections.emptyMap();

        if (!isGuest) {
            userExistenceUseCase.findById(userId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "User not found"));
            isAdmin = userBusinessRoleQueryUseCase.isSystemAdmin(userId);
            userBusinessRoleMap = userBusinessQueryUseCase.getActiveUserBusinessRoleMapByUserId(userId);
        }

        List<NodeBusiness> businesses = isAdmin
                ? businessCardQueryPort.findActiveBusinessesOrderByName()
                : businessCardQueryPort.findActiveVisibleBusinessesOrderByName();

                
        // 이미지 조회
        Set<Long> businessIdsWithImage = attachmentQueryUseCase.findActiveRefIds(
                AttachmentTypeCode.BUSINESS_CARD_IMAGE.getCode(),
                businesses.stream().map(NodeBusiness::getId).toList());
                
        final boolean checkIsAdmin = isAdmin;
        final Map<Long, UserBusinessRoleDto> finalUserBusinessRoleMap = userBusinessRoleMap;
        
        return businesses.stream()
                .map(business -> toResponse(business, finalUserBusinessRoleMap, businessIdsWithImage, checkIsAdmin))
                .toList();
    }

    private BusinessCardResponse toResponse(NodeBusiness business,
            Map<Long, UserBusinessRoleDto> userBusinessRoleMap,
            Set<Long> businessIdsWithImage,
            boolean isAdmin) {
        UserBusinessRoleDto userBusinessRole = userBusinessRoleMap.get(business.getId());
        BusinessCardResponse response = new BusinessCardResponse();
        response.setBusinessId(business.getId());
        response.setBusinessName(business.getName());
        response.setDescription(business.getDescription());
        response.setIsHidden(business.getIsHidden());
        response.setIsMyBusiness(userBusinessRole != null);
        response.setIsPmo(userBusinessRole != null && Role.PMO.getCode().equals(userBusinessRole.getRoleCode()));
        response.setIsAdmin(isAdmin);
        response.setFile(businessIdsWithImage.contains(business.getId())
                ? BusinessImageUrls.of(business.getId())
                : null);
        response.setRegDtm(business.getRegDtm());
        response.setUpdDtm(business.getUpdDtm());
        return response;
    }
}
