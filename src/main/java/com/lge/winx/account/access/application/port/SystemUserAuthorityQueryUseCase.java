package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SystemUserAuthorityQueryUseCase {

    Page<UserAuthorityListItemDto> getAdminUserAuthorities(UserAuthorityListQuery query, Pageable pageable);

    List<UserAuthorityListItemDto> getAdminUserAuthoritiesForExcel(UserAuthorityListQuery query, Pageable pageable);

    Page<UserAuthorityListItemDto> getBusinessUserAuthorities(Long businessId, UserAuthorityListQuery query, Pageable pageable);

    List<UserAuthorityListItemDto> getBusinessUserAuthoritiesForExcel(Long businessId, UserAuthorityListQuery query, Pageable pageable);

    List<BusinessUserSimpleDto> findAllUsersByBusinessId(Long businessId, String lang);
}
