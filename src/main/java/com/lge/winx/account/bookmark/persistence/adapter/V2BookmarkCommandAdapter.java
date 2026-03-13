package com.lge.winx.account.bookmark.persistence.adapter;

import com.lge.winx.account.bookmark.persistence.entity.V2BookmarkEntity;
import com.lge.winx.account.bookmark.persistence.port.V2BookmarkCommandPort;
import com.lge.winx.account.bookmark.persistence.repository.V2BookmarkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class V2BookmarkCommandAdapter implements V2BookmarkCommandPort {

    private final V2BookmarkRepository v2BookmarkRepository;

    @Override
    public void save(Long userId, Long businessId, String menuCode) {
        v2BookmarkRepository.save(new V2BookmarkEntity(String.valueOf(userId), businessId, menuCode));
    }

    @Override
    public void deleteBy(Long userId, Long businessId, String menuCode) {
        v2BookmarkRepository.deleteByUserIdAndNodeBusinessIdAndMenuCode(
                String.valueOf(userId), businessId, menuCode);
    }
}
