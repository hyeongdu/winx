package com.lge.winx.account.bookmark.persistence.port;

import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import java.util.List;

public interface V2BookmarkQueryPort {

    boolean existsBy(Long userId, Long businessId, String menuCode);

    List<BookmarkMenuItemDto> findBookmarkMenus(Long userId, Long businessId, String roleCode);
}
