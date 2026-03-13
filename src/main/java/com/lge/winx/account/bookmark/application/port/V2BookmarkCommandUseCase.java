package com.lge.winx.account.bookmark.application.port;

public interface V2BookmarkCommandUseCase {

    void addBookmark(Long businessId, String menuCode);

    void removeBookmark(Long businessId, String menuCode);
}
