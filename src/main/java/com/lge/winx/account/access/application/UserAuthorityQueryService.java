package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import com.lge.winx.account.access.application.port.UserAuthorityQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserAuthorityListQueryPort;
import com.lge.winx.biz.syslog.application.port.UserInformationExcelSystemLogUseCase;
import com.lge.winx.common.enums.SystemLogActionTypeCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class UserAuthorityQueryService implements UserAuthorityQueryUseCase {

    private final UserAuthorityListQueryPort userAuthorityListQueryPort;
    private final UserInformationExcelSystemLogUseCase userInformationExcelSystemLogUseCase;

    @Override
    @PreAuthorize("@authzService.isSystemAdmin()")
    public Page<UserAuthorityListItemDto> getAdminUserAuthorities(UserAuthorityListQuery query, Pageable pageable) {
        Page<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, pageable);
        log.debug("===> [UserAuthorityQueryService] admin user authorities queried. businessId={}, totalElements={}",
                query.businessId(), result.getTotalElements());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.isSystemAdmin()")
    public List<UserAuthorityListItemDto> getAdminUserAuthoritiesForExcel(UserAuthorityListQuery query, Pageable pageable) {
        List<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, resolveSort(pageable));
        userInformationExcelSystemLogUseCase.save(query.businessId(), SystemLogActionTypeCode.EXCEL_DOWNLOAD);
        log.debug("===> [UserAuthorityQueryService] admin user authorities excel queried. businessId={}, size={}",
                query.businessId(), result.size());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_VIEW')")
    public Page<UserAuthorityListItemDto> getBusinessUserAuthorities(Long businessId, UserAuthorityListQuery query, Pageable pageable) {
        Page<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, pageable);
        log.debug("===> [UserAuthorityQueryService] business user authorities queried. businessId={}, totalElements={}",
                businessId, result.getTotalElements());
        return result;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_EXCEL_DOWNLOAD')")
    public List<UserAuthorityListItemDto> getBusinessUserAuthoritiesForExcel(Long businessId, UserAuthorityListQuery query, Pageable pageable) {
        List<UserAuthorityListItemDto> result = userAuthorityListQueryPort.findUserAuthorities(query, resolveSort(pageable));
        userInformationExcelSystemLogUseCase.save(businessId, SystemLogActionTypeCode.EXCEL_DOWNLOAD);
        log.debug("===> [UserAuthorityQueryService] business user authorities excel queried. businessId={}, size={}",
                businessId, result.size());
        return result;
    }

    @Override
    // @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'USER_INFORMATION_VIEW')")
    public List<BusinessUserSimpleDto> findAllUsersByBusinessId(Long businessId) {
        List<BusinessUserSimpleDto> result = userAuthorityListQueryPort.findAllUsersByBusinessId(businessId);
        log.debug("===> [UserAuthorityQueryService] business users queried. businessId={}, size={}",
                businessId, result.size());
        return result;
    }

    private Sort resolveSort(Pageable pageable) {
        if (pageable == null || pageable.getSort().isUnsorted()) {
            return Sort.by(Sort.Direction.DESC, "regDtm");
        }
        return pageable.getSort();
    }
}
