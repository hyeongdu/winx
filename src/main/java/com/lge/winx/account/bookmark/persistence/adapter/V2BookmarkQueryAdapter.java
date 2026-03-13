package com.lge.winx.account.bookmark.persistence.adapter;

import com.lge.winx.account.bookmark.application.dto.BookmarkMenuItemDto;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkQueryPort;
import com.lge.winx.account.bookmark.persistence.repository.V2BookmarkRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class V2BookmarkQueryAdapter implements V2BookmarkQueryPort {

    private final V2BookmarkRepository v2BookmarkRepository;

    @Override
    public boolean existsBy(Long userId, Long businessId, String menuCode) {
        return v2BookmarkRepository.existsByUserIdAndNodeBusinessIdAndMenuCode(
                String.valueOf(userId), businessId, menuCode);
    }

    @Override
    public List<BookmarkMenuItemDto> findBookmarkMenus(Long userId, Long businessId, String roleCode) {
        return v2BookmarkRepository.findBookmarkMenus(String.valueOf(userId), businessId, roleCode).stream()
                .map(row -> new BookmarkMenuItemDto(row.getMenuCode(), row.getMenuName()))
                .toList();
    }
}
