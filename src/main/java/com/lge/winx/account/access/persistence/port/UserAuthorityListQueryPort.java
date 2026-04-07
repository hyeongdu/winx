package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.BusinessUserSimpleQueryRow;
import com.lge.winx.account.access.application.dto.UserAuthorityListItemDto;
import com.lge.winx.account.access.application.dto.UserAuthorityListQuery;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public interface UserAuthorityListQueryPort {

    Page<UserAuthorityListItemDto> findUserAuthorities(UserAuthorityListQuery query, Pageable pageable);

    List<UserAuthorityListItemDto> findUserAuthorities(UserAuthorityListQuery query, Sort sort);

    List<BusinessUserSimpleQueryRow> findBusinessUserSimpleRowsByBusinessId(Long businessId);
}
