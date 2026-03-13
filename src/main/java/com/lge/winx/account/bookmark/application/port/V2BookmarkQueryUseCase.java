package com.lge.winx.account.bookmark.application.port;

import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import java.util.List;

public interface V2BookmarkQueryUseCase {

    List<BookmarkMenuItemDto> getBookmarks(Long businessId);
}
