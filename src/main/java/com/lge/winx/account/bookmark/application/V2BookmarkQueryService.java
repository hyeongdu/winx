package com.lge.winx.account.bookmark.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import com.lge.winx.account.bookmark.application.port.V2BookmarkQueryUseCase;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class V2BookmarkQueryService implements V2BookmarkQueryUseCase {

    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final V2BookmarkQueryPort bookmarkQueryPort;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'FAVORITE_VIEW')")
    public List<BookmarkMenuItemDto> getBookmarks(Long businessId) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        String roleCode = userBusinessRoleResolver.getRoleCodeOrThrow(userId, businessId);
        return bookmarkQueryPort.findBookmarkMenus(userId, businessId, roleCode);
    }
}
