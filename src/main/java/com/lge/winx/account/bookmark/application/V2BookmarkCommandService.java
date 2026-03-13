package com.lge.winx.account.bookmark.application;

import com.lge.winx.account.access.application.port.MenuAccessPolicyUseCase;
import com.lge.winx.account.bookmark.application.port.V2BookmarkCommandUseCase;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkCommandPort;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkQueryPort;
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
public class V2BookmarkCommandService implements V2BookmarkCommandUseCase {

    private final MenuAccessPolicyUseCase menuAccessPolicyUseCase;
    private final V2BookmarkQueryPort bookmarkQueryPort;
    private final V2BookmarkCommandPort bookmarkCommandPort;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'FAVORITE_EDIT')")
    public void addBookmark(Long businessId, String menuCode) {
        Long userId = currentUserId();
        validateAccessibleMenu(userId, businessId, menuCode);

        if (bookmarkQueryPort.existsBy(userId, businessId, menuCode)) {
            return;
        }
        bookmarkCommandPort.save(userId, businessId, menuCode);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'FAVORITE_EDIT')")
    public void removeBookmark(Long businessId, String menuCode) {
        Long userId = currentUserId();
        bookmarkCommandPort.deleteBy(userId, businessId, menuCode);
    }

    private void validateAccessibleMenu(Long userId, Long businessId, String menuCode) {
        if (!menuAccessPolicyUseCase.isAccessibleMenu(userId, businessId, menuCode)) {
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }
    }

    private Long currentUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }
}
