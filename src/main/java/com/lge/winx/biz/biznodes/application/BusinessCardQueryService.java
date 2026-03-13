package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.dto.UserBusinessRoleDto;
import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.api.dto.BusinessCardResponse;
import com.lge.winx.biz.biznodes.application.port.BusinessCardQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessCardQueryService implements BusinessCardQueryUseCase {

    private final BusinessCardQueryPort businessCardQueryPort;
    private final UserBusinessQueryUseCase userBusinessQueryUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public List<BusinessCardResponse> getBusinessCards() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "User id not found");
        }

        User user = userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST, "User not found"));
        boolean isAdmin = Boolean.TRUE.equals(user.getIsAdmin());

        Map<Long, UserBusinessRoleDto> userBusinessRoleMap =
                userBusinessQueryUseCase.getActiveUserBusinessRoleMapByUserId(userId);

        List<NodeBusiness> businesses;
        if (isAdmin) {
            businesses = businessCardQueryPort.findActiveBusinessesOrderByName();
        } else {
            businesses = businessCardQueryPort.findActiveVisibleBusinessesOrderByName();
        }

        // TODO: 파일 정보 추가.

        return businesses.stream()
                .map(business -> toResponse(business, userBusinessRoleMap, isAdmin))
                .toList();
    }

    private BusinessCardResponse toResponse(NodeBusiness business,
            Map<Long, UserBusinessRoleDto> userBusinessRoleMap, boolean isAdmin) {
        UserBusinessRoleDto userBusinessRole = userBusinessRoleMap.get(business.getId());
        BusinessCardResponse response = new BusinessCardResponse();
        response.setBusinessId(business.getId());
        response.setBusinessName(business.getName());
        response.setDescription(business.getDescription());
        response.setIsHidden(business.getIsHidden());
        response.setIsMyBusiness(userBusinessRole != null);
        response.setIsPmo(userBusinessRole != null && Role.PMO.getCode().equals(userBusinessRole.getRoleCode()));
        response.setIsAdmin(isAdmin);
        response.setFile(null);
        response.setRegDtm(business.getRegDtm());
        response.setUpdDtm(business.getUpdDtm());
        return response;
    }
}
