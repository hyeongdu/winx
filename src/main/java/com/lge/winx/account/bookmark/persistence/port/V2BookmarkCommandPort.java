package com.lge.winx.account.bookmark.persistence.port;

public interface V2BookmarkCommandPort {

    void save(Long userId, Long businessId, String menuCode);

    void deleteBy(Long userId, Long businessId, String menuCode);
}
