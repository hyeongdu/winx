package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessAccessContextDto;
import com.lge.winx.account.access.application.port.UserBusinessContextQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.entity.Role;
import com.lge.winx.account.access.persistence.repository.RoleJpaRepository;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserBusinessContextQueryService implements UserBusinessContextQueryUseCase {

    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final NodeBusinessRepository nodeBusinessRepository;
    private final RoleJpaRepository roleJpaRepository;

    @Override
    public UserBusinessAccessContextDto getContext(Long userId, Long businessId) {
        NodeBusiness business = nodeBusinessRepository.findByIdAndIsActiveTrue(businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND));

        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ACCESS_DENIED));

        Role role = roleJpaRepository.findById(roleCode)
                .filter(foundRole -> Boolean.TRUE.equals(foundRole.getIsActive()))
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.AUTHZ_USER_BUSINESS_ROLE_INVALID));

        return new UserBusinessAccessContextDto(
                business.getId(),
                business.getName(),
                roleCode,
                role.getName());
    }
}
